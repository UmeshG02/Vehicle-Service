package com.autocare360.service;

import com.autocare360.dto.BillingDtos.*;
import com.autocare360.dto.PageResponse;
import com.autocare360.entity.Feedback;
import com.autocare360.entity.ServiceRequest;
import com.autocare360.enums.Role;
import com.autocare360.enums.ServiceRequestStatus;
import com.autocare360.exception.BadRequestException;
import com.autocare360.exception.ConflictException;
import com.autocare360.exception.ForbiddenException;
import com.autocare360.exception.ResourceNotFoundException;
import com.autocare360.repository.FeedbackRepository;
import com.autocare360.repository.ServiceRequestRepository;
import com.autocare360.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final ServiceRequestRepository srRepository;
    private final DtoMapper mapper;

    public FeedbackService(FeedbackRepository feedbackRepository, ServiceRequestRepository srRepository, DtoMapper mapper) {
        this.feedbackRepository = feedbackRepository;
        this.srRepository = srRepository;
        this.mapper = mapper;
    }

    @Transactional
    public FeedbackResponse submitFeedback(CustomUserDetails user, CreateFeedbackRequest req) {
        ServiceRequest sr = srRepository.findById(req.serviceRequestId())
                .orElseThrow(() -> new ResourceNotFoundException("Service request not found."));
        if (!sr.getCustomer().getId().equals(user.getId())) {
            throw new ForbiddenException("Only the owner of the serviced vehicle can submit feedback.");
        }
        if (sr.getStatus() != ServiceRequestStatus.DELIVERED) {
            throw new BadRequestException("Feedback can only be submitted after vehicle delivery.");
        }
        if (feedbackRepository.existsByServiceRequestId(sr.getId())) {
            throw new ConflictException("Feedback has already been submitted for this service request.");
        }
        Feedback f = new Feedback();
        f.setServiceRequest(sr);
        f.setCustomer(sr.getCustomer());
        f.setOverallRating(req.overallRating());
        f.setServiceQualityRating(req.serviceQualityRating());
        f.setStaffBehaviorRating(req.staffBehaviorRating());
        f.setTimelinessRating(req.timelinessRating());
        f.setComments(req.comments());
        return mapper.toFeedbackResponse(feedbackRepository.save(f));
    }

    @Transactional
    public FeedbackResponse updateFeedback(CustomUserDetails user, Long id, UpdateFeedbackRequest req) {
        Feedback f = feedbackRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback not found."));
        if (!f.getCustomer().getId().equals(user.getId())) {
            throw new ForbiddenException("You can only edit your own feedback.");
        }
        f.setOverallRating(req.overallRating());
        f.setServiceQualityRating(req.serviceQualityRating());
        f.setStaffBehaviorRating(req.staffBehaviorRating());
        f.setTimelinessRating(req.timelinessRating());
        f.setComments(req.comments());
        return mapper.toFeedbackResponse(feedbackRepository.save(f));
    }

    @Transactional(readOnly = true)
    public PageResponse<FeedbackResponse> listFeedback(CustomUserDetails user, Integer minRating, Pageable pageable) {
        Long customerFilter = user.getRole() == Role.CUSTOMER ? user.getId() : null;
        Page<Feedback> page = feedbackRepository.findFiltered(customerFilter, minRating, pageable);
        return PageResponse.from(page.map(mapper::toFeedbackResponse));
    }
}
