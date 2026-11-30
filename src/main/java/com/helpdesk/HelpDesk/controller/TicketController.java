package com.helpdesk.HelpDesk.controller;

import com.helpdesk.HelpDesk.dto.ticket.*;
import com.helpdesk.HelpDesk.service.TicketService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {
    private static final Logger LOGGER = LoggerFactory.getLogger(TicketController.class);
    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    public ResponseEntity<TicketResponse> createTicket(
            @Valid @RequestBody CreateTicketRequest request
    ) {
        LOGGER.info("Create ticket");

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ticketService.createTicket(request));
    }

    @GetMapping
    public ResponseEntity<PagedModel<TicketResponse>> getTickets(
            @ModelAttribute TicketFilter filter,
            Pageable pageable
    ) {
        LOGGER.info("List tickets");

        return ResponseEntity.status(HttpStatus.OK)
                .body(new PagedModel<>(ticketService.getTickets(filter, pageable)));
    }

    @GetMapping("/mine")
    public ResponseEntity<PagedModel<TicketResponse>> getMyTickets(
            @ModelAttribute TicketFilter filter,
            Pageable pageable
    ) {
        LOGGER.info("List my tickets");

        return ResponseEntity.status(HttpStatus.OK)
                .body(new PagedModel<>(ticketService.getMyTickets(filter, pageable)));
    }

    @GetMapping("/archive")
    public ResponseEntity<PagedModel<TicketResponse>> getArchivedTickets(
            @ModelAttribute TicketFilter filter,
            Pageable pageable
    ) {
        LOGGER.info("List archived tickets");

        return ResponseEntity.status(HttpStatus.OK)
                .body(new PagedModel<>(ticketService.getArchivedTickets(filter, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TicketResponse> getTicketById(
            @PathVariable Long id
    ) {
        LOGGER.info("Get ticket {}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(ticketService.getTicketById(id));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<TicketResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTicketStatusRequest request
    ) {
        LOGGER.info("Update status of ticket {}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(ticketService.updateTicketStatus(id, request));
    }

    @PatchMapping("/{id}/priority")
    public ResponseEntity<TicketResponse> updatePriority(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTicketPriorityRequest request
    ) {
        LOGGER.info("Update priority of ticket {}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(ticketService.updateTicketPriority(id, request));
    }

    @PatchMapping("/{id}/assignee")
    public ResponseEntity<TicketResponse> updateAssignee(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTicketAssigneeRequest request
    ) {
        LOGGER.info("Update assignee of ticket {}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(ticketService.updateTicketAssignee(id, request));
    }

    @PatchMapping("/{id}/archive")
    public ResponseEntity<TicketResponse> archiveTicket(
            @PathVariable Long id
    ) {
        LOGGER.info("Archive ticket {}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(ticketService.archiveTicket(new ArchiveTicketRequest(id)));
    }
}
