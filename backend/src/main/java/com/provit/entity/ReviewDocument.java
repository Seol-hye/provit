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

/** 첨삭 당시 서류 사본 */
@Entity
@Table(name = "T_REVIEW_DOCUMENT")
@DynamicInsert
@Getter
@Setter
public class ReviewDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_REVIEW_DOCUMENT")
    @SequenceGenerator(name = "SEQ_T_REVIEW_DOCUMENT", sequenceName = "SEQ_T_REVIEW_DOCUMENT", allocationSize = 1)
    private Long reviewDocumentNum;

    private Long reviewNum;

    private String documentType;

    private Integer sourceDocumentNum;

    private String documentTitle;

    @Temporal(TemporalType.TIMESTAMP)
    private Date sourceUpdatedAt;

    @Column(length = Length.LONG32)
    private String sourceSnapshotJson;

    private String originalFileName;

    @Column(length = Length.LONG32)
    private byte[] pdfSnapshot;

    @Column(name = "DOCUMENT_SUMMARY", length = Length.LONG32)
    private String summary;
}
