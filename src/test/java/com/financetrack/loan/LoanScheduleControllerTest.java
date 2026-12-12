package com.financetrack.loan;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LoanScheduleControllerTest {
    private LoanRepository loans;
    private LoanScheduleController controller;

    @BeforeEach void setup() {
        loans = mock(LoanRepository.class);
        controller = new LoanScheduleController(loans);
    }

    private void setupLoan(LocalDate firstDate, int months) {
        Loan loan = mock(Loan.class);
        when(loan.getFirstEmiDate()).thenReturn(firstDate);
        when(loan.getTenureMonths()).thenReturn(months);
        when(loans.findById(1L)).thenReturn(Optional.of(loan));
    }

    @Test void retainsWeekdayWhenNoHolidaySpecified() {
        setupLoan(LocalDate.of(2027, 1, 8), 1); // Friday
        var schedule = controller.getSchedule(1L, null);
        assertEquals(1, schedule.size());
        assertEquals(LocalDate.of(2027, 1, 8), schedule.get(0).dueDate());
        assertFalse(schedule.get(0).shifted());
        assertEquals(1, schedule.get(0).installmentNumber());
    }

    @Test void shiftsSundayAndHolidayToTuesday() {
        setupLoan(LocalDate.of(2027, 1, 10), 2); // Sunday
        var schedule = controller.getSchedule(1L, List.of(LocalDate.of(2027, 1, 11)));
        assertEquals(2, schedule.size());
        assertEquals(LocalDate.of(2027, 1, 10), schedule.get(0).originalDate());
        assertEquals(LocalDate.of(2027, 1, 12), schedule.get(0).dueDate());
        assertTrue(schedule.get(0).shifted());
        assertEquals(LocalDate.of(2027, 2, 10), schedule.get(1).dueDate());
    }

    @Test void movesSaturdayToMonday() {
        setupLoan(LocalDate.of(2027, 1, 9), 1);
        assertEquals(LocalDate.of(2027, 1, 11),
                controller.getSchedule(1L, List.of()).get(0).dueDate());
    }

    @Test void adjustsMonthEndCorrectly() {
        setupLoan(LocalDate.of(2027, 1, 31), 3);
        var schedule = controller.getSchedule(1L, null);
        assertEquals(LocalDate.of(2027, 2, 28), schedule.get(1).originalDate());
        assertEquals(LocalDate.of(2027, 3, 1), schedule.get(1).dueDate());
        assertEquals(LocalDate.of(2027, 3, 31), schedule.get(2).originalDate());
    }

    @Test void missingLoanReturns404() {
        when(loans.findById(99L)).thenReturn(Optional.empty());
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.getSchedule(99L, null));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
