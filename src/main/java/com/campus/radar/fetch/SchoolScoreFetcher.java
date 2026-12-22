package com.campus.radar.fetch;

import com.campus.radar.model.StudentProfile;
import java.util.Collections;
import java.util.List;

/**
 * 校方二课积分对接预留接口（飞书第四章 SchoolScoreFetcher）。
 * 后续用于把学校真实 Excel / API 的 1865 人数据按 3NF 拆入本系统。
 * 当前为空壳，不参与主链路；U06 预留扩展指向此接口。
 */
public interface SchoolScoreFetcher {
    String name();
    List<StudentProfile> fetchProfiles();
}
