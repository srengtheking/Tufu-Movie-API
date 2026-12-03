package com.tufu.movie.users.service;

import java.util.List;

import com.tufu.movie.users.dto.UserRequest;
import com.tufu.movie.users.dto.UserResponse;
import com.tufu.movie.users.dto.UserStatusRequest;

public interface UserService {
	
    UserResponse create(UserRequest request);

    List<UserResponse> findAll();

    UserResponse findById(Long id);

    UserResponse update(Long id, UserRequest request);

    UserResponse updateStatus(Long id, UserStatusRequest request);

    void delete(Long id);

}
