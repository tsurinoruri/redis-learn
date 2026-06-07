package com.example.demmmo.domain.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.demmmo.api.ProductCreateRequest;
import com.example.demmmo.api.ProductUpdateRequest;
import com.example.demmmo.domain.db.ProductEntity;
import com.example.demmmo.domain.db.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@AllArgsConstructor
public class ManualCachingProductService implements  ProductService{

    private final ProductRepository productRepository;
    private final RedisTemplate<String, ProductEntity> redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String  CACHE_KEY_PREFIX = "product:";
    private static final long TTL_MINUTES = 1;

    @Override
    public ProductEntity create(ProductCreateRequest createRequest) {
        log.info("Creating product in DB: {}", createRequest.name());
        ProductEntity product = ProductEntity.builder()
                .name(createRequest.name())
                .price(createRequest.price())
                .description(createRequest.description())
                .build();
        return productRepository.save(product);
    }

    @Override
    public ProductEntity update(Long id, ProductUpdateRequest updateRequest) {

        log.info("Updating product in DB: {}", id);
        ProductEntity product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found: " + id));

        if (updateRequest.price() != null) {
            product.setPrice(updateRequest.price());
        }
        if (updateRequest.description() != null) {
            product.setDescription(updateRequest.description());
        }

        var savedProduct = productRepository.save(product);

        String key = CACHE_KEY_PREFIX + id;
        log.info("Updating product from cache: {}", id);

        redisTemplate.delete(key);
        return savedProduct;
    }

    @SneakyThrows
    @Override
    public ProductEntity getById(Long id) {
        log.info("Getting product: id={}", id);

        var cacheKey = CACHE_KEY_PREFIX + id;
        ProductEntity entityFromCache = redisTemplate.opsForValue()
                        .get(cacheKey);

        if(entityFromCache != null){
            log.info("Product found in cache id={}", id);
            return entityFromCache;
        }

        ProductEntity entityFromDb = productRepository.findById(id)
                        .orElseThrow(() -> new EntityNotFoundException("Not found entity"));

        log.info("Product not found in cacheid={}", id);
        redisTemplate.opsForValue().set("product-" + id, entityFromDb, TTL_MINUTES, TimeUnit.MINUTES);

        return entityFromDb;
    }


    @Override
    public void delete(Long id) {
        log.info("Deleting product from DB: {}", id);
        if (!productRepository.existsById(id)) {
            throw new RuntimeException("Product not found: " + id);
        }

        String key = CACHE_KEY_PREFIX + id;

        productRepository.deleteById(id);

        log.info("Deleting product from cache: {}", id);
        redisTemplate.delete(key);
    }
}
