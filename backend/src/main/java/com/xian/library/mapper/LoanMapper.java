package com.xian.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xian.library.entity.Loan;
import com.xian.library.vo.LoanVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface LoanMapper extends BaseMapper<Loan> {

    List<LoanVO> selectLoanViews(@Param("readerId") Long readerId, @Param("activeOnly") boolean activeOnly);

    LoanVO selectLoanView(@Param("id") Long id);
}
