package com.bookshelf.bookshelfapi.service;

import com.bookshelf.bookshelfapi.exception.BusinessRuleException;
import com.bookshelf.bookshelfapi.exception.InvalidFieldException;
import com.bookshelf.bookshelfapi.exception.ResourceNotFoundException;
import com.bookshelf.bookshelfapi.logging.LogSupport;
import com.bookshelf.bookshelfapi.model.Book;
import com.bookshelf.bookshelfapi.model.Category;
import com.bookshelf.bookshelfapi.model.Tag;
import com.bookshelf.bookshelfapi.repository.BookRepository;
import com.bookshelf.bookshelfapi.repository.CategoryRepository;
import com.bookshelf.bookshelfapi.repository.LoanRepository;
import com.bookshelf.bookshelfapi.repository.TagRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.data.core.PropertyPath;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Read-only by default; methods that modify data override this with their own @Transactional
@Service
@Transactional(readOnly = true)
public class BookService {

    private static final Logger log = LoggerFactory.getLogger(BookService.class);

    private final BookRepository bookRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;
    private final LoanRepository loanRepository;
    private final FileStorageService fileStorageService;

    // Constructor injection — Spring automatically provides the dependencies
    public BookService(BookRepository bookRepository,
                       CategoryRepository categoryRepository,
                       TagRepository tagRepository,
                       LoanRepository loanRepository,
                       FileStorageService fileStorageService) {
        this.bookRepository = bookRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.loanRepository = loanRepository;
        this.fileStorageService = fileStorageService;
    }

    // Null filters mean "don't filter"; text filters become "" so the query never binds nulls for them
    public Page<Book> filterBooksPaginated(String keyword, Long categoryId, String language,
                                           boolean availableOnly, Pageable pageable) {
        // @Query methods don't check sort fields up front; this throws PropertyReferenceException (a 400) for unknown ones
        pageable.getSort().forEach(order -> PropertyPath.from(order.getProperty(), Book.class));

        Page<Book> page = bookRepository.filterBooks(
                keyword == null ? "" : keyword.trim(),
                categoryId,
                language == null ? "" : language.trim(),
                availableOnly ? 1 : 0,
                pageable);
        log.debug("Listed books: keyword='{}', categoryId={}, language='{}', availableOnly={}, page={}, returned={}/{}",
                LogSupport.safe(keyword == null ? "" : keyword), categoryId,
                LogSupport.safe(language == null ? "" : language), availableOnly,
                pageable.getPageNumber(), page.getNumberOfElements(), page.getTotalElements());
        return page;
    }

    public List<String> getLanguages() {
        return bookRepository.findAllLanguages();
    }

    // bookId -> copies currently on loan, for one page of books in a single query
    public Map<Long, Long> countCopiesOnLoan(Collection<Book> books) {
        Map<Long, Long> counts = new HashMap<>();
        if (books.isEmpty()) {
            return counts;
        }
        List<Long> ids = books.stream().map(Book::getId).toList();
        for (Object[] row : loanRepository.countActiveLoansByBook(ids)) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return counts;
    }

    public Page<Book> searchBooksPaginated(String keyword, Pageable pageable) {
        log.debug("Searching books by keyword '{}'", LogSupport.safe(keyword));
        return bookRepository.findByTitleContainingIgnoreCase(keyword, pageable);
    }

    public List<Book> getBooksByAuthor(String name) {
        log.debug("Searching books by author '{}'", LogSupport.safe(name));
        return bookRepository.findByAuthor(name);
    }

    public Optional<Book> getBookById(Long id) {
        log.debug("Looking up book id={}", id);
        return bookRepository.findById(id);
    }

    private Book findBookOrThrow(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("book.notFound", id));
    }

    @Transactional
    public Book createBook(Book book, Long categoryId) {
        // Ids are generated by the database; an id in the request body must not overwrite an existing row.
        // The category is only set through ?categoryId, as on update.
        book.setId(null);
        book.setCategory(null);
        if (categoryId != null) {
            Category category = categoryRepository.findById(categoryId)
                    .orElseThrow(() -> new ResourceNotFoundException("category.notFound", categoryId));
            book.setCategory(category);
        }
        Book saved = bookRepository.save(book);
        log.info("Book created: id={}, title='{}', categoryId={}, copies={}, by user '{}'",
                saved.getId(), LogSupport.safe(saved.getTitle()), categoryId, saved.getCopiesAvailable(),
                LogSupport.currentUser());
        return saved;
    }

    @Transactional
    public Book updateBook(Long id, Book updatedBook, Long categoryId) {
        Book book = findBookOrThrow(id);

        book.setTitle(updatedBook.getTitle());
        book.setAuthor(updatedBook.getAuthor());
        book.setDescription(updatedBook.getDescription());
        book.setReplacementCost(updatedBook.getReplacementCost());
        book.setCopiesAvailable(updatedBook.getCopiesAvailable());
        book.setIsbn(updatedBook.getIsbn());
        book.setLanguage(updatedBook.getLanguage());
        book.setShelfLocation(updatedBook.getShelfLocation());

        if (categoryId != null) {
            Category category = categoryRepository.findById(categoryId)
                    .orElseThrow(() -> new ResourceNotFoundException("category.notFound", categoryId));
            book.setCategory(category);
        }

        Book saved = bookRepository.save(book);
        log.info("Book updated: id={}, title='{}', categoryId={}, by user '{}'",
                saved.getId(), LogSupport.safe(saved.getTitle()), categoryId, LogSupport.currentUser());
        return saved;
    }

    // Updates only the keys present in the body (lab bonus PATCH). Unknown keys are rejected.
    @Transactional
    public Book patchBook(Long id, Map<String, Object> updates) {
        Book book = findBookOrThrow(id);
        if (updates == null || updates.isEmpty()) {
            log.debug("Patch for book id={} had no fields; nothing changed", id);
            return book;
        }

        for (Map.Entry<String, Object> entry : updates.entrySet()) {
            String field = entry.getKey();
            Object value = entry.getValue();
            switch (field) {
                case "title" -> book.setTitle(requireText(field, value));
                case "author" -> book.setAuthor(requireText(field, value));
                case "description" -> book.setDescription(optionalText(field, value));
                case "isbn" -> book.setIsbn(optionalText(field, value));
                case "language" -> book.setLanguage(requireText(field, value));
                case "shelfLocation" -> book.setShelfLocation(optionalText(field, value));
                case "replacementCost" -> book.setReplacementCost(requireDecimal(field, value));
                case "copiesAvailable" -> book.setCopiesAvailable(requireInteger(field, value));
                case "categoryId" -> {
                    if (value == null) {
                        book.setCategory(null);
                    } else {
                        Long categoryId = requireLong(field, value);
                        Category category = categoryRepository.findById(categoryId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                        "category.notFound", categoryId));
                        book.setCategory(category);
                    }
                }
                default -> throw new InvalidFieldException("patch.unknownField", field);
            }
        }

        Book saved = bookRepository.save(book);
        log.info("Book patched: id={}, fields={}, by user '{}'",
                saved.getId(), LogSupport.safe(updates.keySet()), LogSupport.currentUser());
        return saved;
    }

    private static String requireText(String field, Object value) {
        if (value == null) {
            throw new InvalidFieldException("patch.null", field);
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            throw new InvalidFieldException("patch.blank", field);
        }
        return text;
    }

    private static String optionalText(String field, Object value) {
        if (value == null) {
            return null;
        }
        if (!(value instanceof String) && !(value instanceof Number) && !(value instanceof Boolean)) {
            throw new InvalidFieldException("patch.string", field);
        }
        String text = value.toString().trim();
        return text.isEmpty() ? null : text;
    }

    private static BigDecimal requireDecimal(String field, Object value) {
        if (value == null) {
            throw new InvalidFieldException("patch.null", field);
        }
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException ex) {
            throw new InvalidFieldException("patch.number", field);
        }
    }

    private static Integer requireInteger(String field, Object value) {
        if (value == null) {
            throw new InvalidFieldException("patch.null", field);
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.valueOf(value.toString());
        } catch (NumberFormatException ex) {
            throw new InvalidFieldException("patch.integer", field);
        }
    }

    private static Long requireLong(String field, Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.valueOf(value.toString());
        } catch (NumberFormatException ex) {
            throw new InvalidFieldException("patch.number", field);
        }
    }

    @Transactional
    public void deleteBook(Long id) {
        Book book = findBookOrThrow(id);
        if (loanRepository.existsByBookIdAndReturnedAtIsNull(id)) {
            throw new BusinessRuleException("book.onLoan", book.getTitle());
        }
        String coverImage = book.getCoverImageFileName();
        bookRepository.delete(book);
        fileStorageService.delete(coverImage);
        log.info("Book deleted: id={}, title='{}', by user '{}'",
                id, LogSupport.safe(book.getTitle()), LogSupport.currentUser());
    }

    @Transactional
    public Book uploadCoverImage(Long id, MultipartFile file) {
        Book book = findBookOrThrow(id);
        String oldCover = book.getCoverImageFileName();

        String storedFileName = fileStorageService.storeImage(file);
        book.setCoverImageFileName(storedFileName);
        Book saved = bookRepository.save(book);

        fileStorageService.delete(oldCover);
        log.info("Cover uploaded for book id={}: file='{}', by user '{}'",
                id, LogSupport.safe(storedFileName), LogSupport.currentUser());
        return saved;
    }

    @Transactional
    public Book removeCoverImage(Long id) {
        Book book = findBookOrThrow(id);
        String oldCover = book.getCoverImageFileName();
        if (oldCover == null) {
            log.debug("Book id={} has no cover to remove", id);
            return book;
        }

        book.setCoverImageFileName(null);
        Book saved = bookRepository.save(book);

        fileStorageService.delete(oldCover);
        log.info("Cover removed from book id={}: file='{}', by user '{}'",
                id, LogSupport.safe(oldCover), LogSupport.currentUser());
        return saved;
    }

    public Resource getCoverImage(Long id) {
        Book book = findBookOrThrow(id);
        if (book.getCoverImageFileName() == null) {
            throw new ResourceNotFoundException("book.noCover", id);
        }
        return fileStorageService.load(book.getCoverImageFileName());
    }

    @Transactional
    public Book addTagToBook(Long bookId, Long tagId) {
        Book book = findBookOrThrow(bookId);
        Tag tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new ResourceNotFoundException("tag.notFound", tagId));
        book.addTag(tag);
        Book saved = bookRepository.save(book);
        log.info("Tag id={} added to book id={} by user '{}'", tagId, bookId, LogSupport.currentUser());
        return saved;
    }

    @Transactional
    public Book removeTagFromBook(Long bookId, Long tagId) {
        Book book = findBookOrThrow(bookId);
        Tag tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new ResourceNotFoundException("tag.notFound", tagId));
        book.removeTag(tag);
        Book saved = bookRepository.save(book);
        log.info("Tag id={} removed from book id={} by user '{}'", tagId, bookId, LogSupport.currentUser());
        return saved;
    }

    public List<Book> getBooksByCategory(Long categoryId) {
        return bookRepository.findByCategoryId(categoryId);
    }

    public List<Book> getAvailableBooksByCategory(Long categoryId) {
        return bookRepository.findByCategoryIdAndCopiesAvailableGreaterThan(categoryId, 0);
    }

    public List<Book> getBooksByReplacementCost(BigDecimal min, BigDecimal max) {
        return bookRepository.findByReplacementCostRange(min, max);
    }

    public List<Book> getBooksByTag(String tagName) {
        return bookRepository.findByTagName(tagName);
    }
}
