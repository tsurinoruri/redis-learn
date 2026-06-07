package com.example.demmmo.domain.service;


import com.example.demmmo.api.ProductCreateRequest;
import com.example.demmmo.api.ProductUpdateRequest;
import com.example.demmmo.domain.db.ProductEntity;

public interface ProductService {
    ProductEntity create(ProductCreateRequest createRequest);
    ProductEntity update(Long id, ProductUpdateRequest updateRequest);
    ProductEntity getById(Long id);
    void delete(Long id);
}