package com.bookshelf.bookshelfapi.service;

import com.bookshelf.bookshelfapi.dto.LoanRequest;
import com.bookshelf.bookshelfapi.exception.BusinessRuleException;
import com.bookshelf.bookshelfapi.exception.ResourceNotFoundException;
import com.bookshelf.bookshelfapi.logging.LogSupport;
import com.bookshelf.bookshelfapi.model.Book;
import com.bookshelf.bookshelfapi.model.Loan;
import com.bookshelf.bookshelfapi.model.LoanStatus;
import com.bookshelf.bookshelfapi.repository.BookRepository;
import com.bookshelf.bookshelfapi.repository.LoanRepository;
import org.springframework.data.core.PropertyPath;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

// Read-only by default; methods that modify data override this with their own @Transactional
@Service
@Transactional(readOnly = true)
public class LoanService {

    private static final Logger log = LoggerFactory.getLogger(LoanService.class);

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;

    public LoanService(LoanRepository loanRepository, BookRepository bookRepository) {
        this.loanRepository = loanRepository;
        this.bookRepository = bookRepository;
    }

    // A null status means every loan
    public Page<Loan> searchLoans(LoanStatus status, String keyword, Pageable pageable) {
        pageable.getSort().forEach(order -> PropertyPath.from(order.getProperty(), Loan.class));
        Page<Loan> page = loanRepository.search(
                keyword == null ? "" : keyword.trim(),
                status == null ? "ALL" : status.name(),
                LocalDate.now(),
                pageable);
        log.debug("Listed loans: status={}, keyword='{}', page={}, returned={}/{}",
                status == null ? "ALL" : status, LogSupport.safe(keyword == null ? "" : keyword), pageable.getPageNumber(),
                page.getNumberOfElements(), page.getTotalElements());
        return page;
    }

    public Loan getLoan(Long id) {
        return loanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("loan.notFound", id));
    }

    public Map<String, Long> getSummary() {
        Map<String, Long> summary = new LinkedHashMap<>();
        summary.put("active", loanRepository.countByReturnedAtIsNull());
        summary.put("overdue", loanRepository.countByReturnedAtIsNullAndDueDateBefore(LocalDate.now()));
        summary.put("returned", loanRepository.countByReturnedAtIsNotNull());
        return summary;
    }

    // Saving the loan and taking a copy off the shelf happen together or not at all
    @Transactional
    public Loan lendBook(LoanRequest request) {
        Book book = bookRepository.findById(request.getBookId())
                .orElseThrow(() -> new ResourceNotFoundException("book.notFound", request.getBookId()));

        if (book.getCopiesAvailable() <= 0) {
            throw new BusinessRuleException("loan.noCopies", book.getTitle());
        }
        String email = request.getBorrowerEmail().trim();
        if (loanRepository.existsByBookIdAndBorrowerEmailIgnoreCaseAndReturnedAtIsNull(book.getId(), email)) {
            throw new BusinessRuleException("loan.duplicate", email, book.getTitle());
        }

        book.setCopiesAvailable(book.getCopiesAvailable() - 1);
        bookRepository.save(book);

        LocalDate today = LocalDate.now();
        Loan loan = new Loan(book, request.getBorrowerName().trim(), email, today, today.plusDays(request.getDays()));
        Loan saved = loanRepository.save(loan);
        log.info("Loan created: id={}, bookId={}, borrower='{}', due={}, copiesLeft={}, by user '{}'",
                saved.getId(), book.getId(), LogSupport.safe(email), saved.getDueDate(),
                book.getCopiesAvailable(), LogSupport.currentUser());
        return saved;
    }

    // Marking the loan returned and putting the copy back on the shelf happen together or not at all
    @Transactional
    public Loan returnLoan(Long id) {
        Loan loan = getLoan(id);
        if (loan.getReturnedAt() != null) {
            throw new BusinessRuleException("loan.alreadyReturned", loan.getReturnedAt());
        }

        loan.setReturnedAt(LocalDate.now());
        Book book = loan.getBook();
        book.setCopiesAvailable(book.getCopiesAvailable() + 1);
        bookRepository.save(book);
        Loan saved = loanRepository.save(loan);
        log.info("Loan returned: id={}, bookId={}, copiesLeft={}, by user '{}'",
                saved.getId(), book.getId(), book.getCopiesAvailable(), LogSupport.currentUser());
        return saved;
    }
}
