package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.dto.request.AuthenticationRequest;
import com.javabuilder.javabuilderdevops.dto.response.AuthenticationResponse;
import com.nimbusds.jose.JOSEException;

import java.text.ParseException;

public interface AuthenticationService {

    AuthenticationResponse authenticate(AuthenticationRequest request);

    AuthenticationResponse refreshToken(String refreshToken);

    void logout(String refreshToken) throws ParseException, JOSEException;
}
