package com.example.sharemebackend.controller;

import com.example.sharemebackend.dto.categories.CategoryResponse;
import com.example.sharemebackend.mappers.CategoriesMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/categories")
public class CategoryController {
    private final CategoriesMapper categoriesMapper;

    public CategoryController(CategoriesMapper categoriesMapper) {
        this.categoriesMapper = categoriesMapper;
    }

    @GetMapping
    public List<CategoryResponse> listCategories() {
        return categoriesMapper.listEnabledCategories();
    }
}
