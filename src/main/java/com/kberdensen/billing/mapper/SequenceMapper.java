package com.kberdensen.billing.mapper;

import org.apache.ibatis.annotations.*;

public interface SequenceMapper {
    // FOR UPDATE locks the row until the caller's transaction ends, so numbers are never repeated.
    @Select("SELECT next_value FROM document_sequences WHERE doc_type = #{type} FOR UPDATE")
    long lockNext(String type);

    @Update("UPDATE document_sequences SET next_value = next_value + 1 WHERE doc_type = #{type}")
    void increment(String type);
}
