package com.xian.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xian.library.common.BusinessException;
import com.xian.library.dto.LoanCreateRequest;
import com.xian.library.entity.BookCopy;
import com.xian.library.entity.LibraryUser;
import com.xian.library.entity.Loan;
import com.xian.library.mapper.BookCopyMapper;
import com.xian.library.mapper.LibraryUserMapper;
import com.xian.library.mapper.LoanMapper;
import com.xian.library.vo.LoanVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class LoanService {

    private final LoanMapper loanMapper;
    private final BookCopyMapper copyMapper;
    private final LibraryUserMapper userMapper;

    @Value("${app.loan.days:30}")
    private int loanDays;

    public LoanService(LoanMapper loanMapper, BookCopyMapper copyMapper, LibraryUserMapper userMapper) {
        this.loanMapper = loanMapper;
        this.copyMapper = copyMapper;
        this.userMapper = userMapper;
    }

    /**
     * 借出：事务内先以条件更新抢占副本，只有从 AVAILABLE 改成 BORROWED 成功才插入借阅记录。
     * 两个馆员同时操作同一条码时，条件更新只会成功一次。
     */
    @Transactional
    public LoanVO borrow(LoanCreateRequest request) {
        LibraryUser reader = userMapper.selectOne(new LambdaQueryWrapper<LibraryUser>()
                .eq(LibraryUser::getReaderNo, request.getReaderNo().trim()));
        if (reader == null) {
            throw new BusinessException(404, "读者号不存在");
        }
        if (!"READER".equals(reader.getRole())) {
            throw new BusinessException(400, "该账号不是读者，不能办理借阅");
        }

        BookCopy copy = copyMapper.selectOne(new LambdaQueryWrapper<BookCopy>()
                .eq(BookCopy::getBarcode, request.getBarcode().trim()));
        if (copy == null) {
            throw new BusinessException(404, "图书条码不存在");
        }

        int updated = copyMapper.borrowCopy(copy.getId());
        if (updated == 0) {
            throw new BusinessException(409, "该副本已借出或暂不可借");
        }

        int days = request.getDays() == null ? loanDays : Math.min(Math.max(request.getDays(), 1), 90);
        LocalDateTime now = LocalDateTime.now();
        Loan loan = new Loan();
        loan.setReaderId(reader.getId());
        loan.setCopyId(copy.getId());
        loan.setBorrowedAt(now);
        loan.setDueAt(now.plusDays(days));
        loanMapper.insert(loan);
        return decorate(loanMapper.selectLoanView(loan.getId()));
    }

    /**
     * 归还：重复提交同一归还请求时直接返回已归还结果，不重复恢复库存。
     */
    @Transactional
    public LoanVO returnLoan(Long loanId) {
        Loan loan = loanMapper.selectById(loanId);
        if (loan == null) {
            throw new BusinessException(404, "借阅记录不存在");
        }
        if (loan.getReturnedAt() != null) {
            return decorate(loanMapper.selectLoanView(loanId));
        }

        int updated = loanMapper.update(null, new LambdaUpdateWrapper<Loan>()
                .eq(Loan::getId, loanId)
                .isNull(Loan::getReturnedAt)
                .set(Loan::getReturnedAt, LocalDateTime.now()));
        if (updated > 0) {
            copyMapper.update(null, new LambdaUpdateWrapper<BookCopy>()
                    .eq(BookCopy::getId, loan.getCopyId())
                    .set(BookCopy::getStatus, "AVAILABLE"));
        }
        return decorate(loanMapper.selectLoanView(loanId));
    }

    public List<LoanVO> listByReader(Long readerId) {
        return decorate(loanMapper.selectLoanViews(readerId, false));
    }

    public List<LoanVO> listAll(boolean activeOnly) {
        return decorate(loanMapper.selectLoanViews(null, activeOnly));
    }

    private List<LoanVO> decorate(List<LoanVO> loans) {
        loans.forEach(this::decorate);
        return loans;
    }

    private LoanVO decorate(LoanVO loan) {
        if (loan == null) {
            return null;
        }
        if (loan.getReturnedAt() != null) {
            loan.setOverdue(false);
            loan.setStatus("RETURNED");
        } else if (loan.getDueAt() != null && loan.getDueAt().isBefore(LocalDateTime.now())) {
            loan.setOverdue(true);
            loan.setStatus("OVERDUE");
        } else {
            loan.setOverdue(false);
            loan.setStatus("ON_LOAN");
        }
        return loan;
    }
}
