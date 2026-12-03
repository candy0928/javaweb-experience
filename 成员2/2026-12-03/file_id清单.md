> 更新：本文件为上传前的历史快照；2026-12-03已完成20张真实图片交付，当前清单见同目录《图片file_id交付清单.md》。

# 成员2真实file_id清单

交付目录按要求使用2026-12-03；实际审查日期2026-12-02。本轮只读检查，不生成/上传素材、不INSERT file_info、不执行初始化或重置脚本。

## 检查范围及事实

项目分支feature/M2-identify-upload-vertical-slice，HEAD=ac0d48de8b29369a1187eba610a30200cd84f0df。最新origin/main=ce3c4eb6536bc5f6be91bbfcc6da21aec91db806，未合并。

通过现有senzhi_dev@127.0.0.1连接127.0.0.1:3306/senzhi，只读查询MySQL8.4.13及information_schema。实际只有10张基础表：api_config、biz_history、bulletin、notification、operation_log、sys_org、sys_org_member、sys_role、sys_user、sys_user_role。

**file_info表不存在，无法进行COUNT(file_info)或取得任何真实file_id。可交付且通过核验的图片0条、音频0条。** 这是缺少表和记录的结果，不是“已经对存在的表COUNT得到0”，也不代表整个磁盘没有文件。

| 介质 | 最低要求 | 已确认可交付数量 | 缺少数量 | 当前阻塞 |
| --- | ---: | ---: | ---: | --- |
| IMAGE | 20 | 0 | 20 | 无file_info表，无数据库候选 |
| AUDIO | 20 | 0 | 20 | 无file_info表，无数据库候选 |
| 合计 | 40 | 0 | 40 | 不能提供任何可用ID |

## 实际清单

当前无真实记录，以下仅保留表头，不填占位ID或伪造记录。

| file_id | media_type | file_type | 文件大小（字节） | deleted | 磁盘存在 | FileService读取 | 文件可用状态 |
| --- | --- | --- | --- | --- | --- | --- | --- |

磁盘及FileService检查状态：**未逐条执行**，因为没有数据库候选。不能把没有候选写成“所有文件存在且读取通过”。当前未发现运行中的Java/Tomcat进程；不启动Tomcat，也不模拟其他用户登录来宣称真实认证通过。

现有存储优先读取JVM属性senzhi.m2.uploadRoot；无配置时使用user.home/senzhi/runtime/upload/identify（当前Java环境通常为C:/Users/LENOVO/senzhi/runtime/upload/identify）。本轮没有通过目录扫描把测试素材或残留文件变成业务file_id；没有数据库元数据的磁盘文件不能列入清单。

## 后续补齐要求（本轮未执行）

1. 组长授权并准备正确数据库/表，不能重跑含DROP的正式schema来省事。
2. 由合法用户通过既有IdentifyFileService或统一上传接口，上传真实合法且有用途/来源的素材；每份文件真实落盘并入库。不能直接INSERT、复制ID、创建虚假业务行，不能为凑数重复上传同一素材。
3. 对每个候选核验deleted=0、media_type、MIME、实际大小及存储根目录，使用该文件拥有者的合法登录态调用metadataMine/openMine并完整读取；失败项单列且不计入可交付数量。其他用户记录不能绕过Service归属保护读取。
4. 图片JPG/JPEG/PNG最大20MiB；音频MP3/WAV最大10MiB。仅文件头协议测试夹具不直接认定为成员4可用的音频样本，需确认真实可用素材及授权来源。
5. 跨模块初始化若使用不同上传者的私有文件，需要组长/成员4确认样本用途和访问授权；不要把数据库账号能SELECT理解为应用用户能读取所有文件。

## 60条species_sample数量问题

最新主干species_sample有UNIQUE(file_id)，一份媒体一条样本。最低20图片+20音频只提供40个独立file_id，不能直接生成60条不同样本；另外20份有效文件的来源/分工需要组长与成员4确认。当前0份，既未满足40份最低要求，也未满足60条样本需要的独立文件条件。

本清单不伪造ID，不声称完成数据库、磁盘或Service真实读取验收。
