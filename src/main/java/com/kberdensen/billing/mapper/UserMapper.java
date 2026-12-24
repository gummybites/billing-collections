package com.kberdensen.billing.mapper;

import com.kberdensen.billing.model.AppUser;
import org.apache.ibatis.annotations.*;

public interface UserMapper {
    @Select("SELECT id, username, password_hash AS passwordHash, role FROM users WHERE username = #{username}")
    @ConstructorArgs({
        @Arg(column = "id", javaType = Long.class, id = true),
        @Arg(column = "username", javaType = String.class),
        @Arg(column = "passwordHash", javaType = String.class),
        @Arg(column = "role", javaType = String.class)
    })
    AppUser findByUsername(String username);

    @Insert("INSERT INTO users (username, password_hash, role) VALUES (#{username}, #{hash}, #{role})")
    void insert(@Param("username") String username, @Param("hash") String hash, @Param("role") String role);
}
