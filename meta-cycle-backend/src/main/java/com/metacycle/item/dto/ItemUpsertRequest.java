package com.metacycle.item.dto;

import com.metacycle.item.entity.ConditionLevel;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record ItemUpsertRequest(
        @NotNull(message = "请选择物品分类")
        Long categoryId,

        @NotBlank(message = "物品名称不能为空")
        @Size(max = 100, message = "物品名称不能超过 100 个字符")
        String title,

        @Size(max = 2000, message = "物品描述不能超过 2000 个字符")
        String description,

        @NotNull(message = "请选择物品成色")
        ConditionLevel conditionLevel,

        @Size(max = 64, message = "校区名称不能超过 64 个字符")
        String campus,

        @Size(max = 128, message = "自提地点不能超过 128 个字符")
        String pickupLocation,

        @NotNull(message = "请设置是否开放买断")
        Boolean saleEnabled,

        @DecimalMin(value = "0.01", message = "买断价格必须大于 0")
        @DecimalMax(value = "99999999.99", message = "买断价格超出限制")
        @Digits(integer = 8, fraction = 2, message = "买断价格最多保留两位小数")
        BigDecimal salePrice,

        @NotNull(message = "请设置是否开放租借")
        Boolean rentEnabled,

        @DecimalMin(value = "0.01", message = "日租金必须大于 0")
        @DecimalMax(value = "99999999.99", message = "日租金超出限制")
        @Digits(integer = 8, fraction = 2, message = "日租金最多保留两位小数")
        BigDecimal dailyRent,

        @DecimalMin(value = "0.00", message = "押金不能为负数")
        @DecimalMax(value = "99999999.99", message = "押金超出限制")
        @Digits(integer = 8, fraction = 2, message = "押金最多保留两位小数")
        BigDecimal depositAmount,

        @Size(max = 6, message = "每件物品最多添加 6 个标签")
        List<@Size(min = 1, max = 16, message = "单个标签长度须为 1-16 个字符") String> tags,

        @Size(max = 9, message = "每件物品最多上传 9 张图片")
        List<@NotBlank @Pattern(regexp = "^(/uploads/|https?://)\\S+$", message = "图片地址格式不正确") String> images
) {
}
