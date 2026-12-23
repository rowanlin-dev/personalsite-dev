package com.ims.mapper;

import com.ims.entity.Feedback;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface FeedbackMapper {

    Long count(@Param("page") String page,
               @Param("type") String type,
               @Param("status") Integer status);

    List<Feedback> findPage(@Param("page") String page,
                            @Param("type") String type,
                            @Param("status") Integer status,
                            @Param("offset") Integer offset,
                            @Param("size") Integer size);

    int insert(Feedback feedback);

    int updateStatus(@Param("id") Integer id, @Param("status") Integer status);

    int deleteById(@Param("id") Integer id);
}
