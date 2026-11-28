package com.bloom.bloomschool.auth.controller;

import com.bloom.bloomschool.auth.dto.*;
import com.bloom.bloomschool.auth.service.AuthService;
import com.bloom.bloomschool.auth.utils.ApiResponse;
import com.bloom.bloomschool.auth.utils.GenericResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final GenericResponse genericResponse;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<Object>> login(@RequestBody @Valid LoginRequestDTO req) {
        return genericResponse.response(authService.login(req), HttpStatus.OK);
    }

    @PostMapping("/2fa/verify")
    public ResponseEntity<ApiResponse<Object>> verify2FA(@RequestBody @Valid TwoFactorVerificationDTO req) {
        return genericResponse.response(authService.verify2FA(req), HttpStatus.OK);
    }

    @PostMapping("/otp/resend")
    public ResponseEntity<ApiResponse<Object>> resendOTP(@RequestBody @Valid OtpResendRequestDTO req) {
        authService.resendOTP(req);
        return genericResponse.response(null, HttpStatus.OK);
    }

    @PostMapping("/otp/validate")
    public ResponseEntity<ApiResponse<Object>> validateOTP(@RequestBody @Valid OtpValidateRequestDTO req) {
        LoginResponse isValid = authService.verifyOtp(req);
        return genericResponse.response(isValid, HttpStatus.OK);
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Object>> changePassword(@RequestBody @Valid ChangePasswordRequestDTO req) {
        authService.changePassword(req);
        return genericResponse.response(null, HttpStatus.OK);
    }
    @PostMapping("/request-change-password")
    public ResponseEntity<ApiResponse<Object>> requestChangePassword(@RequestBody @Valid ChangePasswordRequestDTO req){
        authService.requestChangePassword(req);
        return genericResponse.response(null, HttpStatus.OK);
    }

    @PostMapping("/set-password")
    public ResponseEntity<ApiResponse<Object>> setPassword(@RequestBody @Valid SetPasswordRequestDTO req) {
        return genericResponse.response(authService.setPassword(req), HttpStatus.OK);
    }

    @PostMapping("/2fa/toggle")
    public ResponseEntity<ApiResponse<Object>> toggle2FA(Principal principal) {
        authService.toggle2FA(principal.getName());
        return genericResponse.response(null, HttpStatus.OK);
    }


}