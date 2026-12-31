package com.provit.dao.community.impl;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.provit.dao.JpaDaoSupport;
import com.provit.dao.community.ReportDAO;
import com.provit.dto.community.ReportDTO;
import com.provit.entity.Report;
import com.provit.entity.User;

import jakarta.persistence.EntityManager;

@Repository
public class ReportDAOImpl extends JpaDaoSupport implements ReportDAO {

    public ReportDAOImpl(EntityManager em) {
        super(em);
    }

    @Override
    public int checkDuplicateReport(ReportDTO dto) {
        return count("""
                select count(r) from Report r
                where r.reporter.userNum = :reporterNum and r.targetType = :targetType and r.targetNum = :targetNum
                """, "reporterNum", dto.getReporterNum(), "targetType", dto.getTargetType(),
                "targetNum", dto.getTargetNum());
    }

    @Override
    @Transactional
    public void insertReport(ReportDTO dto) {
        Report report = new Report();
        report.setReporter(ref(User.class, dto.getReporterNum()));
        report.setTargetType(dto.getTargetType());
        report.setTargetNum(dto.getTargetNum());
        report.setReportReason(dto.getReportReason());
        report.setReportStatus("PENDING");
        insert(report);
    }
}
