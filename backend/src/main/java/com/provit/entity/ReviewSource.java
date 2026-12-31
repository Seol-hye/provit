package com.provit.entity;

import java.io.Serializable;

import org.hibernate.Length;
import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** 일관성 문제의 근거 문장 */
@Entity
@Table(name = "T_REVIEW_SOURCE")
@IdClass(ReviewSource.Key.class)
@DynamicInsert
@Getter
@Setter
public class ReviewSource {

    @Id
    private Long consistencyNum;

    @Id
    private Integer displayOrder;

    private Long reviewNum;

    private Long reviewDocumentNum;

    @Column(name = "SECTION_NAME")
    private String section;

    @Column(name = "SOURCE_CONTENT", length = Length.LONG32)
    private String text;

    private Integer pageNumber;

    public record Key(Long consistencyNum, Integer displayOrder) implements Serializable {
    }
}
