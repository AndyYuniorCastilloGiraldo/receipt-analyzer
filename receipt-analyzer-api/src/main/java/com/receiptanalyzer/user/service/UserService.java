package com.receiptanalyzer.user.service;

import com.receiptanalyzer.user.dto.UserResponse;

public interface UserService {

    UserResponse findByEmail(String email);
}
