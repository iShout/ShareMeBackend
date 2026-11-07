package com.example.sharemebackend.mappers;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.sharemebackend.dto.categories.CategoryResponse;
import com.example.sharemebackend.entity.Categories;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CategoriesMapper extends BaseMapper<Categories> {
    @Select("""
            SELECT id, name, slug
            FROM categories
            WHERE enabled = TRUE
            ORDER BY sort_order ASC, id ASC
            """)
    List<CategoryResponse> listEnabledCategories();
}
