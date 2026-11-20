package com.petclinic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.entity.SysDict;

import java.util.List;

/**
 * 字典服务接口
 */
public interface DictService extends IService<SysDict> {

    /**
     * 根据字典类型获取字典项列表 (按 sort_order 升序)
     */
    List<SysDict> getByDictType(String dictType);
}
