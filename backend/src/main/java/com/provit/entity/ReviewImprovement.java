package com.provit.entity;

import org.hibernate.Length;
import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** 첨삭 결과: 개선점 */
@Entity
@Table(name = "T_REVIEW_IMPROVEMENT")
@DynamicInsert
@Getter
@Setter
public class ReviewImprovement {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_REVIEW_IMPROVEMENT")
    @SequenceGenerator(name = "SEQ_T_REVIEW_IMPROVEMENT", sequenceName = "SEQ_T_REVIEW_IMPROVEMENT", allocationSize = 1)
    private Long improvementNum;

    private Long reviewDocumentNum;

    private Integer displayOrder;

    @Column(name = "SECTION_NAME")
    private String section;

    @Column(name = "IMPROVEMENT_TITLE")
    private String title;

    @Column(name = "ISSUE_CONTENT", length = Length.LONG32)
    private String issue;

    @Column(name = "ORIGINAL_CONTENT", length = Length.LONG32)
    private String original;

    @Column(name = "SUGGESTED_CONTENT", length = Length.LONG32)
    private String suggestion;

    @Column(name = "REASON_CONTENT", length = Length.LONG32)
    private String reason;
}
