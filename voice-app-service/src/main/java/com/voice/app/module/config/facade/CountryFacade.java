package com.voice.app.module.config.facade;

import com.voice.app.module.config.model.response.CountryVO;
import com.voice.config.model.CountryItem;
import com.voice.config.service.CountryService;
import com.voice.infrastructure.media.MediaStorageService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 客户端国家列表。规则和缓存都在 Core。
 *
 * @author scx
 */
@Service
public class CountryFacade {
    @Resource
    private CountryService countries;
    /** 旗帜库存的是对象键，返回给客户端时拼成公开地址。 */
    @Resource
    private MediaStorageService storage;

    /**
     * 全部启用国家。后台改过之后，下一次请求会重新装入缓存。
     *
     * @return 按排序从小到大
     */
    public List<CountryVO> list() {
        List<CountryItem> source = countries.enabled();
        List<CountryVO> items = new ArrayList<>(source.size());
        for (CountryItem item : source) {
            // 停用国家已在 Core 去掉。旗帜只回公开地址，对象键不给客户端。
            items.add(new CountryVO(item.getId(), item.getName(), item.getAlpha2(), item.getAlpha3(),
                    item.getNumericCode(), item.getDialCode(), storage.publicUrl(item.getFlagKey()), item.getSort()));
        }
        return items;
    }
}
