package com.voice.app.module.config.facade;

import com.voice.app.module.config.model.response.BannerVO;
import com.voice.config.model.BannerItem;
import com.voice.config.service.BannerService;
import com.voice.infrastructure.media.MediaStorageService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 客户端 Banner。规则和缓存都在 Core。
 *
 * @author scx
 */
@Service
public class BannerFacade {
    /** Banner 规则和缓存。 */
    @Resource
    private BannerService banners;
    /** 库存的是对象键，返回给客户端时拼成公开地址。 */
    @Resource
    private MediaStorageService storage;

    /**
     * 某个位置当前生效的 Banner。
     *
     * @param placement HOME 或 DISCOVER
     * @return 按排序从小到大
     */
    public List<BannerVO> list(String placement) {
        List<BannerItem> source = banners.effective(placement);
        List<BannerVO> items = new ArrayList<>(source.size());
        for (BannerItem item : source) {
            // 生效和排序已在 Core 完成，这里不再按时间滤一遍。
            items.add(view(item));
        }
        return items;
    }

    /**
     * 拼公开地址。跳转目标原样返回，含义由 jumpType 和 pageCode 决定。
     */
    private BannerVO view(BannerItem item) {
        // 排序值和时间窗口已经用过，客户端按返回顺序展示，这两项不回传。
        return new BannerVO(item.getId(), storage.publicUrl(item.getImageKey()), item.getJumpType(),
                item.getPageCode(), item.getJumpTarget());
    }
}
