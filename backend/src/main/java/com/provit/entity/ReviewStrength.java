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

/** 첨삭 결과: 강점 */
@Entity
@Table(name = "T_REVIEW_STRENGTH")
@DynamicInsert
@Getter
@Setter
public class ReviewStrength {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_REVIEW_STRENGTH")
    @SequenceGenerator(name = "SEQ_T_REVIEW_STRENGTH", sequenceName = "SEQ_T_REVIEW_STRENGTH", allocationSize = 1)
    private Long strengthNum;

    private Long reviewNum;

    private Long reviewDocumentNum;

    private Integer displayOrder;

    @Column(name = "STRENGTH_CONTENT", length = Length.LONG32)
    private String title;

    @Column(name = "STRENGTH_REASON", length = Length.LONG32)
    private String reason;

    @Column(name = "STRENGTH_SUGGESTION", length = Length.LONG32)
    private String suggestion;

    @Column(name = "STRENGTH_SOURCES_JSON", length = Length.LONG32)
    private String sourcesJson;
}
