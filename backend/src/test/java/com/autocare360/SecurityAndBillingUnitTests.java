package com.autocare360;

import com.autocare360.config.AppProperties;
import com.autocare360.entity.ServiceRequest;
import com.autocare360.entity.User;
import com.autocare360.enums.Role;
import com.autocare360.exception.TooManyRequestsException;
import com.autocare360.repository.ServiceRequestRepository;
import com.autocare360.security.CustomUserDetails;
import com.autocare360.security.CustomUserDetailsService;
import com.autocare360.security.JwtService;
import com.autocare360.security.LoginRateLimiter;
import com.autocare360.util.MoneyUtil;
import com.autocare360.websocket.WebSocketAuthInterceptor;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class SecurityAndBillingUnitTests {

    @Test
    void moneyUtilCalculatesExactBigDecimalTotalsAndNormalizesReg() {
        assertEquals(new BigDecimal("1599.00"), MoneyUtil.lineSubtotal(new BigDecimal("799.5"), 2));
        assertEquals(new BigDecimal("287.82"), MoneyUtil.taxOf(new BigDecimal("1599.00"), new BigDecimal("18.00")));
        assertEquals("KA01AB1234", MoneyUtil.normalizeRegistration(" ka 01  ab 1234 "));
    }

    @Test
    void loginRateLimiterBlocksBruteForceAndResetsOnSuccess() {
        AppProperties props = new AppProperties();
        props.getRateLimit().setLoginMaxAttempts(3);
        props.getRateLimit().setLoginWindowSeconds(60);
        LoginRateLimiter limiter = new LoginRateLimiter(props);

        String key = "127.0.0.1|user@test.example";
        assertDoesNotThrow(() -> limiter.checkAllowed(key));
        limiter.recordFailure(key);
        limiter.recordFailure(key);
        limiter.recordFailure(key);
        assertThrows(TooManyRequestsException.class, () -> limiter.checkAllowed(key));

        limiter.reset(key);
        assertDoesNotThrow(() -> limiter.checkAllowed(key));
    }

    @Test
    void jwtServiceGeneratesValidatesAndRejectsTamperedToken() {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret("dGVzdFNlY3JldEtleUZvckF1dG9DYXJlMzYwVGVzdGluZ011c3RCZUxvbmdFbm91Z2gxMjM0NTY3ODkw");
        props.getJwt().setAccessExpirationMs(60_000L);
        JwtService jwt = new JwtService(props);

        String token = jwt.generateAccessToken(42L, "alice@autocare360.example", Role.CUSTOMER);
        assertTrue(jwt.isValid(token));
        Claims claims = jwt.parseClaims(token);
        assertEquals("alice@autocare360.example", claims.getSubject());
        assertEquals(42, claims.get("uid", Integer.class));
        assertEquals("CUSTOMER", claims.get("role", String.class));
        assertFalse(jwt.isValid(token + "tampered"));

        String rawRefresh = jwt.generateOpaqueRefreshToken();
        assertEquals(jwt.hashToken(rawRefresh), jwt.hashToken(rawRefresh));
        assertNotEquals(rawRefresh, jwt.hashToken(rawRefresh));
    }

    @Test
    void webSocketInterceptorRejectsUnauthenticatedAndUnauthorizedSubscriptions() {
        JwtService jwt = Mockito.mock(JwtService.class);
        CustomUserDetailsService uds = Mockito.mock(CustomUserDetailsService.class);
        ServiceRequestRepository srRepo = Mockito.mock(ServiceRequestRepository.class);
        MessageChannel channel = Mockito.mock(MessageChannel.class);
        WebSocketAuthInterceptor interceptor = new WebSocketAuthInterceptor(jwt, uds, srRepo);

        // 1. CONNECT without Authorization header rejected
        StompHeaderAccessor connectNoAuth = StompHeaderAccessor.create(StompCommand.CONNECT);
        Message<?> msgNoAuth = MessageBuilder.createMessage(new byte[0], connectNoAuth.getMessageHeaders());
        assertThrows(AccessDeniedException.class, () -> interceptor.preSend(msgNoAuth, channel));

        // 2. Setup Customer A (id=1) & Customer B's service request (owner id=2, srId=99)
        User custA = new User();
        custA.setId(1L);
        custA.setEmail("a@test.example");
        custA.setFullName("Cust A");
        custA.setPasswordHash("x");
        custA.setRole(Role.CUSTOMER);
        custA.setActive(true);
        CustomUserDetails principalA = new CustomUserDetails(custA);
        UsernamePasswordAuthenticationToken authA =
                new UsernamePasswordAuthenticationToken(principalA, null, principalA.getAuthorities());

        User custB = new User();
        custB.setId(2L);
        ServiceRequest srB = new ServiceRequest();
        srB.setId(99L);
        srB.setCustomer(custB);
        when(srRepo.findById(99L)).thenReturn(Optional.of(srB));

        // Customer A cannot subscribe to Customer B's service request
        StompHeaderAccessor subOther = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        subOther.setDestination("/topic/service-requests/99");
        subOther.setUser(authA);
        Message<?> msgSubOther = MessageBuilder.createMessage(new byte[0], subOther.getMessageHeaders());
        assertThrows(AccessDeniedException.class, () -> interceptor.preSend(msgSubOther, channel));

        // Customer A cannot subscribe to staff topic
        StompHeaderAccessor subStaff = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        subStaff.setDestination("/topic/staff/service-updates");
        subStaff.setUser(authA);
        Message<?> msgSubStaff = MessageBuilder.createMessage(new byte[0], subStaff.getMessageHeaders());
        assertThrows(AccessDeniedException.class, () -> interceptor.preSend(msgSubStaff, channel));

        // Customer A CAN subscribe to own service request & own notification queue
        ServiceRequest srA = new ServiceRequest();
        srA.setId(10L);
        srA.setCustomer(custA);
        when(srRepo.findById(10L)).thenReturn(Optional.of(srA));

        StompHeaderAccessor subOwn = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        subOwn.setDestination("/topic/service-requests/10");
        subOwn.setUser(authA);
        Message<?> msgSubOwn = MessageBuilder.createMessage(new byte[0], subOwn.getMessageHeaders());
        assertDoesNotThrow(() -> interceptor.preSend(msgSubOwn, channel));

        StompHeaderAccessor subNotif = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        subNotif.setDestination("/user/queue/notifications");
        subNotif.setUser(authA);
        Message<?> msgSubNotif = MessageBuilder.createMessage(new byte[0], subNotif.getMessageHeaders());
        assertDoesNotThrow(() -> interceptor.preSend(msgSubNotif, channel));
    }
}
