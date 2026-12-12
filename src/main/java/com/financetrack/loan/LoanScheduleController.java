
package com.financetrack.loan;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/loans")
public class LoanScheduleController {
    private final LoanScheduleService service;

    @Autowired
    public LoanScheduleController(LoanScheduleService service) {
        this.service = service;
    }

    /** Compatibility constructor for existing controller unit tests. */
    public LoanScheduleController(LoanRepository loanRepository) {
        this(new LoanScheduleService(loanRepository));
    }

    public record EmiSchedule(
            int installmentNumber,
            LocalDate originalDate,
            LocalDate dueDate,
            boolean shifted
    ) {}

    @GetMapping("/{id}/emi-schedule")
    public List<EmiSchedule> getSchedule(
            @PathVariable Long id,
            @RequestParam(required = false) List<LocalDate> holidays) {
        return service.getSchedule(id, holidays);
    }
}
