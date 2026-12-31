package com.provit.entity;

import java.util.Date;

import org.hibernate.Length;
import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.Getter;
import lombok.Setter;

/** AI 첨삭 요청 */
@Entity
@Table(name = "T_DOCUMENT_REVIEW")
@DynamicInsert
@Getter
@Setter
public class DocumentReview {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_DOCUMENT_REVIEW")
    @SequenceGenerator(name = "SEQ_T_DOCUMENT_REVIEW", sequenceName = "SEQ_T_DOCUMENT_REVIEW", allocationSize = 1)
    private Long reviewNum;

    private Integer userNum;

    private String requestId;

    private String requestHash;

    private String reviewTitle;

    private String reviewStatus;

    private String reviewMode;

    private String customCriteria;

    private String instructions;

    @Column(name = "OVERALL_SUMMARY", length = Length.LONG32)
    private String summary;

    @Column(length = Length.LONG32)
    private String careerPreparationJson;

    private String modelName;

    private String promptVersion;

    private Integer responseVersion;

    private String errorMessage;

    @Temporal(TemporalType.TIMESTAMP)
    private Date createdAt;

    @Temporal(TemporalType.TIMESTAMP)
    private Date finishedAt;
}
