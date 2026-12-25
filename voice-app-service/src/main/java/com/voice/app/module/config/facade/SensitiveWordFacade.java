package com.voice.app.module.config.facade;

import com.voice.config.service.SensitiveWordService;
import jakarta.annotation.Resource;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 向客户端提供与后端匹配规则一致的词表。
 *
 * @author scx
 */
@Service
public class SensitiveWordFacade {
    /** 全站敏感词配置。 */
    @Resource
    private SensitiveWordService words;

    /** 返回完整词表，不区分账号语言和在房状态。 */
    public List<String> list() {
        return words.listWords();
    }
}
