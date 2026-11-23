package org.example.merchant.controllers;

import dto.store.CreateStoreDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.merchant.dtos.response.CreateStoreResponseDto;
import org.example.merchant.entities.Store;
import org.example.merchant.services.application.store.StoreLifecycleAppService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Slf4j
@RequiredArgsConstructor
@RequestMapping("/api/v1/merchant/store")

public class StoreController {

    private final StoreLifecycleAppService storeLifecycleAppService;

    @PostMapping("/create")
    public ResponseEntity<CreateStoreResponseDto> createStore(@Valid @RequestBody CreateStoreDto dto) {
        return ResponseEntity.accepted().body(storeLifecycleAppService.createStore(dto));
    }

}
