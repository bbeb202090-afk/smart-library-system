package com.xian.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xian.library.common.BusinessException;
import com.xian.library.dto.BookQuery;
import com.xian.library.dto.BookSaveRequest;
import com.xian.library.entity.Book;
import com.xian.library.mapper.BookCopyMapper;
import com.xian.library.mapper.BookMapper;
import com.xian.library.vo.BookVO;
import com.xian.library.vo.CopyVO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class BookService {

    private final BookMapper bookMapper;
    private final BookCopyMapper copyMapper;

    public BookService(BookMapper bookMapper, BookCopyMapper copyMapper) {
        this.bookMapper = bookMapper;
        this.copyMapper = copyMapper;
    }

    public Page<BookVO> search(BookQuery query) {
        LambdaQueryWrapper<Book> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(Book::getTitle, keyword)
                    .or().like(Book::getAuthor, keyword)
                    .or().like(Book::getIsbn, keyword));
        }
        if (StringUtils.hasText(query.getAuthor())) {
            wrapper.like(Book::getAuthor, query.getAuthor().trim());
        }
        if (StringUtils.hasText(query.getIsbn())) {
            wrapper.like(Book::getIsbn, query.getIsbn().trim());
        }
        wrapper.orderByDesc(Book::getId);

        IPage<Book> result = bookMapper.selectPage(new Page<>(query.safePage(), query.safeSize()), wrapper);
        Page<BookVO> page = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        page.setRecords(result.getRecords().stream().map(this::toVO).toList());
        return page;
    }

    public List<BookVO> searchSimple(String keyword, int limit) {
        BookQuery query = new BookQuery();
        query.setKeyword(keyword);
        query.setSize(limit);
        return search(query).getRecords();
    }

    public BookVO detail(Long id) {
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new BusinessException(404, "图书不存在");
        }
        return toVO(book);
    }

    public List<CopyVO> copies(Long bookId) {
        if (bookMapper.selectById(bookId) == null) {
            throw new BusinessException(404, "图书不存在");
        }
        return copyMapper.selectCopiesByBookId(bookId);
    }

    public BookVO create(BookSaveRequest request) {
        Book book = new Book();
        apply(request, book);
        bookMapper.insert(book);
        return detail(book.getId());
    }

    public BookVO update(Long id, BookSaveRequest request) {
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new BusinessException(404, "图书不存在");
        }
        apply(request, book);
        bookMapper.updateById(book);
        return detail(id);
    }

    private void apply(BookSaveRequest request, Book book) {
        book.setIsbn(request.getIsbn().trim());
        book.setTitle(request.getTitle().trim());
        book.setAuthor(request.getAuthor().trim());
        book.setCategory(request.getCategory());
        book.setPublisher(request.getPublisher());
        book.setPublishYear(request.getPublishYear());
        book.setSummary(request.getSummary());
    }

    private BookVO toVO(Book book) {
        BookVO vo = new BookVO();
        vo.setId(book.getId());
        vo.setIsbn(book.getIsbn());
        vo.setTitle(book.getTitle());
        vo.setAuthor(book.getAuthor());
        vo.setCategory(book.getCategory());
        vo.setPublisher(book.getPublisher());
        vo.setPublishYear(book.getPublishYear());
        vo.setSummary(book.getSummary());
        List<CopyVO> copies = copyMapper.selectCopiesByBookId(book.getId());
        vo.setCopies(copies);
        vo.setTotalCopies(copies.size());
        vo.setAvailableCopies((int) copies.stream()
                .filter(copy -> "AVAILABLE".equals(copy.getStatus()))
                .count());
        return vo;
    }
}
