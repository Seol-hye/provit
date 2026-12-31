package com.provit.entity;

import java.util.Date;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.Getter;
import lombok.Setter;

/** 게시글·댓글 신고 */
@Entity
@Table(name = "T_REPORT")
@DynamicInsert
@Getter
@Setter
public class Report {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_REPORT")
    @SequenceGenerator(name = "SEQ_T_REPORT", sequenceName = "SEQ_T_REPORT", allocationSize = 1)
    private Long reportNum;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "REPORTER_NUM")
    private User reporter;

    private String targetType;

    private Long targetNum;

    private String reportReason;

    private String reportStatus;

    @Temporal(TemporalType.TIMESTAMP)
    private Date reportDate;
}
