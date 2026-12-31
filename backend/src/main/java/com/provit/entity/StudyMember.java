package com.provit.entity;

import java.io.Serializable;
import java.util.Date;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.Getter;
import lombok.Setter;

/** 스터디 참여자 */
@Entity
@Table(name = "T_STUDY_MEMBER")
@IdClass(StudyMember.Key.class)
@DynamicInsert
@Getter
@Setter
public class StudyMember {

    @Id
    private Long studyNum;

    @Id
    private Long userNum;

    @Temporal(TemporalType.TIMESTAMP)
    private Date studyJoinDate;

    public record Key(Long studyNum, Long userNum) implements Serializable {
    }
}
