package com.bookshelf.bookshelfapi.dto;

import jakarta.validation.constraints.*;

// What the librarian submits when lending a copy; dates are set by the server
public class LoanRequest {

    @NotNull(message = "{validation.loan.book.required}")
    private Long bookId;

    @NotBlank(message = "{validation.loan.borrowerName.required}")
    @Size(max = 100, message = "{validation.loan.borrowerName.size}")
    private String borrowerName;

    @NotBlank(message = "{validation.loan.borrowerEmail.required}")
    @Email(message = "{validation.loan.borrowerEmail.invalid}")
    private String borrowerEmail;

    @NotNull(message = "{validation.loan.days.required}")
    @Min(value = 1, message = "{validation.loan.days.min}")
    @Max(value = 60, message = "{validation.loan.days.max}")
    private Integer days;

    public Long getBookId() { return bookId; }
    public void setBookId(Long bookId) { this.bookId = bookId; }

    public String getBorrowerName() { return borrowerName; }
    public void setBorrowerName(String borrowerName) { this.borrowerName = borrowerName; }

    public String getBorrowerEmail() { return borrowerEmail; }
    public void setBorrowerEmail(String borrowerEmail) { this.borrowerEmail = borrowerEmail; }

    public Integer getDays() { return days; }
    public void setDays(Integer days) { this.days = days; }
}
