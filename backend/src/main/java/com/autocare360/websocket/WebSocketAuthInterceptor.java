package com.autocare360.websocket;

import com.autocare360.entity.ServiceRequest;
import com.autocare360.enums.Role;
import com.autocare360.repository.ServiceRequestRepository;
import com.autocare360.security.CustomUserDetails;
import com.autocare360.security.CustomUserDetailsService;
import com.autocare360.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Authenticates STOMP CONNECT frames using JWT and authorizes SUBSCRIBE destinations
 * so customers and mechanics cannot eavesdrop on unauthorized service updates.
 */
@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final ServiceRequestRepository serviceRequestRepository;

    public WebSocketAuthInterceptor(
            JwtService jwtService,
            CustomUserDetailsService userDetailsService,
            ServiceRequestRepository serviceRequestRepository
    ) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.serviceRequestRepository = serviceRequestRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authHeader = accessor.getFirstNativeHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                throw new AccessDeniedException("WebSocket authentication token required.");
            }
            String token = authHeader.substring(7).trim();
            try {
                String email = jwtService.extractEmail(token);
                UserDetails details = userDetailsService.loadUserByUsername(email);
                if (!details.isEnabled() || !details.isAccountNonLocked()) {
                    throw new AccessDeniedException("Account is disabled.");
                }
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
                accessor.setUser(auth);
            } catch (JwtException | IllegalArgumentException ex) {
                throw new AccessDeniedException("Invalid or expired WebSocket JWT token.");
            }
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            String dest = accessor.getDestination();
            if (dest == null) {
                throw new AccessDeniedException("Subscription destination required.");
            }
            if (!(accessor.getUser() instanceof UsernamePasswordAuthenticationToken auth)
                    || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
                throw new AccessDeniedException("Unauthenticated WebSocket subscription rejected.");
            }
            authorizeDestination(user, dest);
        }

        return message;
    }

    private void authorizeDestination(CustomUserDetails user, String dest) {
        if (dest.startsWith("/user/queue/notifications")) {
            return;
        }
        if (dest.startsWith("/topic/staff/")) {
            if (user.getRole() == Role.CUSTOMER) {
                throw new AccessDeniedException("Customers cannot subscribe to staff topics.");
            }
            return;
        }
        if (dest.startsWith("/topic/service-requests/")) {
            String idPart = dest.substring("/topic/service-requests/".length());
            Long srId;
            try {
                srId = Long.parseLong(idPart);
            } catch (NumberFormatException e) {
                throw new AccessDeniedException("Invalid service request topic.");
            }
            if (user.getRole() == Role.ADMIN || user.getRole() == Role.SERVICE_ADVISOR) {
                return;
            }
            Optional<ServiceRequest> srOpt = serviceRequestRepository.findById(srId);
            if (srOpt.isEmpty()) {
                throw new AccessDeniedException("Service request not found.");
            }
            ServiceRequest sr = srOpt.get();
            if (user.getRole() == Role.CUSTOMER && sr.getCustomer().getId().equals(user.getId())) {
                return;
            }
            if (user.getRole() == Role.MECHANIC && sr.getMechanic() != null
                    && sr.getMechanic().getId().equals(user.getId())) {
                return;
            }
            throw new AccessDeniedException("Not authorized to subscribe to this service request.");
        }
        throw new AccessDeniedException("Unauthorized subscription destination.");
    }
}
