package com.provit.controller.admin;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.provit.common.ResponseCode;
import com.provit.dto.admin.AdminUserDTO;
import com.provit.dto.admin.AdminUserRequestDTO;
import com.provit.dto.auth.UserDTO;
import com.provit.dto.response.ApiResponse;
import com.provit.dto.common.PageResponseDTO;
import com.provit.service.admin.AdminUserService;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    @Autowired
    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponseDTO<AdminUserDTO>>> getUserList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) String status) {

        PageResponseDTO<AdminUserDTO> response = adminUserService.getUserList(page, size, keyword, status);
        return ResponseEntity.ok(new ApiResponse<>(ResponseCode.SUCCESS, response));
    }

    @PutMapping("/{userNum}/status")
    public ResponseEntity<ApiResponse<String>> updateUserBlockStatus(
            @PathVariable("userNum") Long userNum,
            @RequestBody AdminUserRequestDTO requestDTO) {

        adminUserService.updateUserBlockStatus(userNum, requestDTO);
        return ResponseEntity.ok(new ApiResponse<>(ResponseCode.SUCCESS, "계정 상태가 변경되었습니다."));
    }
}
