package com.voice.app.module.room.model.request;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import java.io.IOException;

/**
 * 拒绝将浮点数或字符串隐式转换为麦位数量。
 *
 * @author scx
 */
public class RoomIntegerReader extends JsonDeserializer<Integer> {
    /** 在参数校验之前拒绝截断，例如 6.9 不能作为 6 麦。 */
    @Override
    public Integer deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        if (!parser.hasToken(JsonToken.VALUE_NUMBER_INT)) {
            return context.reportInputMismatch(Integer.class, "必须传入整数");
        }
        return parser.getIntValue();
    }
}
