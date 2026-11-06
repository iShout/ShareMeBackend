package com.example.sharemebackend.mappers;

import com.example.sharemebackend.dto.categories.CategoryResponse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CategoriesMapper {
    @Select("""
            SELECT id, name, slug
            FROM categories
            WHERE enabled = TRUE
            ORDER BY sort_order ASC, id ASC
            """)
    List<CategoryResponse> listEnabledCategories();
}
