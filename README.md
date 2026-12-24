# MoreCopperBlock 2.1.1

适用于 Minecraft 26.4.1，使用 NeoForge 26.4.1.5-beta 和 Java 25 构建。

五种合金方块按铜锭的平均氧化程度着色。戴上全息眼镜，雕纹合金铜块朝向你的那一面会显示 CopperCode，记录全部 216 枚铜锭的顺序、氧化程度和涂蜡状态。

用编码器可以把中英文、换行和表情写入雕纹合金铜块。戴上全息眼镜，用离线识别页拍屏，即可读回文本。每块最多存 78 字节 UTF-8 文本。

[合成与扫码指南](CopperCode.md) · [离线识别页](tools/coppercode.html)（保存 HTML 文件后用浏览器打开）

[下载模组](https://github.com/CHENKONGowo/MoreCopperBlock/releases/latest) · [更新日志与升级说明](CHANGELOG.md)

Installation information
=======

This template repository can be directly cloned to get you started with a new
mod. Simply create a new repository cloned from this one, by following the
instructions provided by [GitHub](https://docs.github.com/en/repositories/creating-and-managing-repositories/creating-a-repository-from-a-template).

Once you have your clone, simply open the repository in the IDE of your choice. The usual recommendation for an IDE is either IntelliJ IDEA or Eclipse.

If at any point you are missing libraries in your IDE, or you've run into problems you can
run `gradlew --refresh-dependencies` to refresh the local cache. `gradlew clean` to reset everything 
{this does not affect your code} and then start the process again.

Mapping Names:
============
By default, the MDK is configured to use the official mapping names from Mojang for methods and fields 
in the Minecraft codebase. These names are covered by a specific license. All modders should be aware of this
license. For the latest license text, refer to the mapping file itself, or the reference copy here:
https://github.com/NeoForged/NeoForm/blob/main/Mojang.md

Additional Resources: 
==========
Community Documentation: https://docs.neoforged.net/  
NeoForged Discord: https://discord.neoforged.net/
