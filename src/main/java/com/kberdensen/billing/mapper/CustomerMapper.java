package com.kberdensen.billing.mapper;

import com.kberdensen.billing.model.Customer;
import org.apache.ibatis.annotations.*;
import java.util.List;

public interface CustomerMapper {
    @Select("SELECT * FROM customers ORDER BY name")
    List<Customer> findAll();

    @Select("SELECT * FROM customers WHERE id = #{id}")
    Customer findById(Long id);

    @Insert("INSERT INTO customers (name, address, email) VALUES (#{name}, #{address}, #{email})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insert(Customer customer);
}
