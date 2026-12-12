
package com.financetrack.loan;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/loans")
public class LoanScheduleController {

    private final LoanRepository loanRepository;

    public LoanScheduleController(LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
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

        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Loan not found"));

        Set<LocalDate> holidayDates = holidays == null
                ? Set.of()
                : new HashSet<>(holidays);

        List<EmiSchedule> schedule = new ArrayList<>();

        for (int i = 0; i < loan.getTenureMonths(); i++) {

            LocalDate original =
                    loan.getFirstEmiDate().plusMonths(i);

            LocalDate adjusted = original;

            while (adjusted.getDayOfWeek() == DayOfWeek.SATURDAY
                    || adjusted.getDayOfWeek() == DayOfWeek.SUNDAY
                    || holidayDates.contains(adjusted)) {

                adjusted = adjusted.plusDays(1);
            }

            schedule.add(new EmiSchedule(
                    i + 1,
                    original,
                    adjusted,
                    !original.equals(adjusted)
            ));
        }

        return schedule;
    }
}