package com.xian.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xian.library.common.BusinessException;
import com.xian.library.dto.CopySaveRequest;
import com.xian.library.entity.BookCopy;
import com.xian.library.mapper.BookCopyMapper;
import com.xian.library.mapper.BookMapper;
import com.xian.library.vo.CopyVO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class CopyService {

    private final BookCopyMapper copyMapper;
    private final BookMapper bookMapper;

    public CopyService(BookCopyMapper copyMapper, BookMapper bookMapper) {
        this.copyMapper = copyMapper;
        this.bookMapper = bookMapper;
    }

    public CopyVO create(CopySaveRequest request) {
        if (request.getBookId() == null) {
            throw new BusinessException(400, "请选择所属书目");
        }
        if (!StringUtils.hasText(request.getBarcode())) {
            throw new BusinessException(400, "请输入图书条码");
        }
        if (bookMapper.selectById(request.getBookId()) == null) {
            throw new BusinessException(404, "图书不存在");
        }
        ensureBarcodeUnique(request.getBarcode(), null);

        BookCopy copy = new BookCopy();
        copy.setBookId(request.getBookId());
        copy.setBarcode(request.getBarcode().trim());
        copy.setShelfId(request.getShelfId());
        copy.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : "AVAILABLE");
        copyMapper.insert(copy);
        return copyMapper.selectCopyView(copy.getId());
    }

    public CopyVO update(Long id, CopySaveRequest request) {
        BookCopy copy = copyMapper.selectById(id);
        if (copy == null) {
            throw new BusinessException(404, "副本不存在");
        }
        if (StringUtils.hasText(request.getBarcode()) && !request.getBarcode().trim().equals(copy.getBarcode())) {
            ensureBarcodeUnique(request.getBarcode(), id);
            copy.setBarcode(request.getBarcode().trim());
        }
        if (request.getShelfId() != null) {
            copy.setShelfId(request.getShelfId());
        }
        if (StringUtils.hasText(request.getStatus())) {
            copy.setStatus(request.getStatus());
        }
        copyMapper.updateById(copy);
        return copyMapper.selectCopyView(id);
    }

    private void ensureBarcodeUnique(String barcode, Long excludeId) {
        LambdaQueryWrapper<BookCopy> wrapper = new LambdaQueryWrapper<BookCopy>()
                .eq(BookCopy::getBarcode, barcode.trim());
        if (excludeId != null) {
            wrapper.ne(BookCopy::getId, excludeId);
        }
        if (copyMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(409, "条码已存在");
        }
    }
}
