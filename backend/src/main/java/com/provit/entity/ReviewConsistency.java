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

/** 첨삭 결과: 서류 간 일관성 */
@Entity
@Table(name = "T_REVIEW_CONSISTENCY")
@DynamicInsert
@Getter
@Setter
public class ReviewConsistency {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_REVIEW_CONSISTENCY")
    @SequenceGenerator(name = "SEQ_T_REVIEW_CONSISTENCY", sequenceName = "SEQ_T_REVIEW_CONSISTENCY", allocationSize = 1)
    private Long consistencyNum;

    private Long reviewNum;

    private Integer displayOrder;

    @Column(name = "ISSUE_TYPE")
    private String type;

    @Column(name = "ISSUE_TITLE")
    private String title;

    @Column(length = Length.LONG32)
    private String recommendation;
}
