package com.provit.controller.document;

import java.nio.charset.StandardCharsets;
import java.util.List;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.provit.common.ResponseCode;
import com.provit.common.annotation.LoginUser;
import com.provit.dto.document.CoverLetterDTO;
import com.provit.dto.document.DocumentSummaryDTO;
import com.provit.dto.document.PortfolioCreateRequestDTO;
import com.provit.dto.document.PortfolioDTO;
import com.provit.dto.document.ResumeDetailDTO;
import com.provit.dto.response.ApiResponse;
import com.provit.service.document.DocumentService;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    @Autowired
    public DocumentController(
            DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping("/resumes")
    public ResponseEntity<ApiResponse<ResumeDetailDTO>> createResume(
            @LoginUser Long userNum,
            @RequestBody ResumeDetailDTO resumeDetail) {
        ResumeDetailDTO savedResume = documentService.createResume(
                Math.toIntExact(userNum), resumeDetail);
        return new ResponseEntity<>(
                ApiResponse.success(ResponseCode.CREATED, savedResume),
                HttpStatus.CREATED);
    }

    @PostMapping(value = "/portfolios", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PortfolioDTO>> createPortfolio(
            @LoginUser Long userNum,
            @ModelAttribute PortfolioCreateRequestDTO portfolioRequest) {
        PortfolioDTO savedPortfolio = documentService.createPortfolio(
                Math.toIntExact(userNum), portfolioRequest);
        return new ResponseEntity<>(
                ApiResponse.success(ResponseCode.CREATED, savedPortfolio),
                HttpStatus.CREATED);
    }

    @PostMapping("/cover-letters")
    public ResponseEntity<ApiResponse<CoverLetterDTO>> createCoverLetter(
            @LoginUser Long userNum,
            @RequestBody CoverLetterDTO coverLetter) {
        CoverLetterDTO savedCoverLetter = documentService.createCoverLetter(
                Math.toIntExact(userNum), coverLetter);
        return new ResponseEntity<>(
                ApiResponse.success(ResponseCode.CREATED, savedCoverLetter),
                HttpStatus.CREATED);
    }

    @PutMapping("/resumes/{resumeNum}")
    public ResponseEntity<ApiResponse<ResumeDetailDTO>> updateResume(
            @LoginUser Long userNum,
            @PathVariable int resumeNum,
            @RequestBody ResumeDetailDTO resumeDetail) {
        ResumeDetailDTO updatedResume = documentService.updateResume(
                Math.toIntExact(userNum), resumeNum, resumeDetail);
        return new ResponseEntity<>(
                ApiResponse.success(ResponseCode.SUCCESS, updatedResume), HttpStatus.OK);
    }

    @PutMapping("/cover-letters/{letterNum}")
    public ResponseEntity<ApiResponse<CoverLetterDTO>> updateCoverLetter(
            @LoginUser Long userNum,
            @PathVariable int letterNum,
            @RequestBody CoverLetterDTO coverLetter) {
        CoverLetterDTO updatedCoverLetter = documentService.updateCoverLetter(
                Math.toIntExact(userNum), letterNum, coverLetter);
        return new ResponseEntity<>(
                ApiResponse.success(ResponseCode.SUCCESS, updatedCoverLetter), HttpStatus.OK);
    }

    @DeleteMapping("/resumes/{resumeNum}")
    public ResponseEntity<ApiResponse<Void>> deleteResume(
            @LoginUser Long userNum,
            @PathVariable int resumeNum) {
        documentService.deleteResume(Math.toIntExact(userNum), resumeNum);
        return new ResponseEntity<>(ApiResponse.<Void>success(), HttpStatus.OK);
    }

    @DeleteMapping("/cover-letters/{letterNum}")
    public ResponseEntity<ApiResponse<Void>> deleteCoverLetter(
            @LoginUser Long userNum,
            @PathVariable int letterNum) {
        documentService.deleteCoverLetter(Math.toIntExact(userNum), letterNum);
        return new ResponseEntity<>(ApiResponse.<Void>success(), HttpStatus.OK);
    }

    @DeleteMapping("/portfolios/{portfolioNum}")
    public ResponseEntity<ApiResponse<Void>> deletePortfolio(
            @LoginUser Long userNum,
            @PathVariable int portfolioNum) {
        documentService.deletePortfolio(Math.toIntExact(userNum), portfolioNum);
        return new ResponseEntity<>(ApiResponse.<Void>success(), HttpStatus.OK);
    }

    @GetMapping("/resumes/{resumeNum}")
    public ResponseEntity<ApiResponse<ResumeDetailDTO>> getResume(
            @LoginUser Long userNum,
            @PathVariable int resumeNum) {
        ResumeDetailDTO resume = documentService.getResume(Math.toIntExact(userNum), resumeNum);
        return new ResponseEntity<>(ApiResponse.success(ResponseCode.SUCCESS, resume), HttpStatus.OK);
    }

    @GetMapping("/resumes")
    public ResponseEntity<ApiResponse<List<DocumentSummaryDTO>>> getResumeList(
            @LoginUser Long userNum) {
        List<DocumentSummaryDTO> resumes = documentService.getResumeSummaryList(
                Math.toIntExact(userNum));
        return new ResponseEntity<>(ApiResponse.success(ResponseCode.SUCCESS, resumes), HttpStatus.OK);
    }

    @GetMapping("/cover-letters/{letterNum}")
    public ResponseEntity<ApiResponse<CoverLetterDTO>> getCoverLetter(
            @LoginUser Long userNum,
            @PathVariable int letterNum) {
        CoverLetterDTO coverLetter = documentService.getCoverLetter(
                Math.toIntExact(userNum), letterNum);
        return new ResponseEntity<>(
                ApiResponse.success(ResponseCode.SUCCESS, coverLetter), HttpStatus.OK);
    }

    @GetMapping("/cover-letters")
    public ResponseEntity<ApiResponse<List<DocumentSummaryDTO>>> getCoverLetterList(
            @LoginUser Long userNum) {
        List<DocumentSummaryDTO> coverLetters = documentService.getCoverLetterSummaryList(
                Math.toIntExact(userNum));
        return new ResponseEntity<>(
                ApiResponse.success(ResponseCode.SUCCESS, coverLetters), HttpStatus.OK);
    }

    @GetMapping("/portfolios/{portfolioNum}")
    public ResponseEntity<ApiResponse<PortfolioDTO>> getPortfolio(
            @LoginUser Long userNum,
            @PathVariable int portfolioNum) {
        PortfolioDTO portfolio = documentService.getPortfolio(
                Math.toIntExact(userNum), portfolioNum);
        return new ResponseEntity<>(
                ApiResponse.success(ResponseCode.SUCCESS, portfolio), HttpStatus.OK);
    }

    @GetMapping("/portfolios")
    public ResponseEntity<ApiResponse<List<DocumentSummaryDTO>>> getPortfolioList(
            @LoginUser Long userNum) {
        List<DocumentSummaryDTO> portfolios = documentService.getPortfolioSummaryList(
                Math.toIntExact(userNum));
        return new ResponseEntity<>(
                ApiResponse.success(ResponseCode.SUCCESS, portfolios), HttpStatus.OK);
    }

    @GetMapping(value = "/portfolios/{portfolioNum}/file", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<Resource> downloadPortfolio(
            @LoginUser Long userNum,
            @PathVariable int portfolioNum) {
        PortfolioDTO portfolio = documentService.getPortfolio(Math.toIntExact(userNum), portfolioNum);
        Resource file = documentService.getPortfolioFile(Math.toIntExact(userNum), portfolioNum);
        String filename = portfolio.getOriginalFileName() == null
                ? portfolioNum + ".pdf" : portfolio.getOriginalFileName();
        ContentDisposition contentDisposition = ContentDisposition.attachment()
                .filename(filename, StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(file);
    }
}
