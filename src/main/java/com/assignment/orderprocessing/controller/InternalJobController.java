package com.assignment.orderprocessing.controller;

import com.assignment.orderprocessing.dto.SchedulerRunResponse;
import com.assignment.orderprocessing.service.OrderService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/jobs")
@Hidden
public class InternalJobController {
    private final OrderService orderService;

    public InternalJobController(OrderService orderService) {
     this.orderService = orderService;
    }

    @PostMapping("/pending-to-processing")
    public SchedulerRunResponse runPendingToProcessing() {
        return new SchedulerRunResponse(orderService.movePendingToProcessing());
    }
}
