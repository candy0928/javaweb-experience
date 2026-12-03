# 成员2真实图片file_id交付清单

2026-12-03。环境：http://localhost:2008/senzhi，MySQL本机senzhi；上传账号user01。20张图片全部经真实Session+CSRF正式API生成file_id，未直接INSERT。10植物+10动物，20份原图、20个真实记录。逐张HTTP内容读取、数据库归属/未删除/类型/大小/SHA、磁盘存在及SHA全部一致。以下species_id按本机30物种实际查询对应，本轮不写species_sample/识别结果。

**本机file_id不可直接用于其他成员数据库。统一环境必须用原图经API重新上传，并核对目标species学名与ID；重传结果才是该环境的真实file_id。**

| file_id | species_id | 物种（学名） | 文件名 | 类型 | 来源／许可／作者 | 上传者 | 验证 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | 1 | 银杏 / Ginkgo biloba | 01_Ginkgo_biloba_living.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Ginkgo_biloba_tree_-_geograph.org.uk_-_7011416.jpg)；CC BY-SA 2.0；Philip Halling | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 2 | 2 | 侧柏 / Platycladus orientalis | 02_Platycladus_orientalis_living.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Platycladus_orientalis_foliage_2.jpg)；CC BY-SA 4.0；J.E.K.U.O.S | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 3 | 3 | 油松 / Pinus tabuliformis | 03_Pinus_tabuliformis.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Pinus_tabuliformis_needles_(01).jpg)；CC BY 4.0；謝麗霦 | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 4 | 4 | 国槐 / Sophora japonica | 04_Sophora_japonica.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Sophora_japonica_9-1_B_04.jpg)；CC BY-SA 3.0；Nicor | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 5 | 5 | 白蜡树 / Fraxinus chinensis | 05_Fraxinus_chinensis.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Fraxinus_chinensis_kz03.jpg)；CC BY-SA 4.0；Krzysztof Ziarnek, Kenraiz | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 6 | 6 | 猕猴 / Macaca mulatta | 06_Macaca_mulatta.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Rhesus_macaque_(Macaca_mulatta)_juvenile_head_Kathmandu.jpg)；CC BY-SA 4.0；Charles J. Sharp | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 7 | 7 | 赤腹松鼠 / Callosciurus erythraeus | 07_Callosciurus_erythraeus.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Callosciurus_erythraeus_thaiwanensis_(30657326932).jpg)；CC BY 2.0；LiCheng Shih | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 8 | 8 | 狗獾 / Meles meles | 08_Meles_meles.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Deceased_Meles_meles_-_head.jpg)；CC BY-SA 2.0；Andrew Gray (local userpage) | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 9 | 10 | 红隼 / Falco tinnunculus | 10_Falco_tinnunculus.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Common_kestrel_(Falco_tinnunculus)_female_(IMGP1648r2-DNA).jpg)；CC BY-SA 4.0；Alexey V. Kurochkin | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 10 | 11 | 白皮松 / Pinus bungeana | 11_Pinus_bungeana.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Pinus_bungeana_tree_(23).jpg)；CC BY-SA 4.0；Guillaume Mamdy | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 11 | 14 | 栓皮栎 / Quercus variabilis | 14_Quercus_variabilis.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Quercus_variabilis_UC_Davis_Arboretum_03.jpg)；CC BY 4.0；Awinch1001 | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 12 | 17 | 诸葛菜 / Orychophragmus violaceus | 17_Orychophragmus_violaceus.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Orychophragmus_violaceus_0943.jpg)；Public domain；池田正樹 (talk)masaki ikeda | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 13 | 19 | 连翘 / Forsythia suspensa | 19_Forsythia_suspensa_living.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:%E9%80%A3%E7%BF%B9(%E5%AF%B8%E5%AF%B8%E9%87%91)_Forsythia_suspensa_-%E9%A6%99%E6%B8%AF%E8%8A%B1%E5%B1%95_Hong_Kong_Flower_Show-_(9213337301).jpg)；CC BY-SA 2.0；阿橋 HQ | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 14 | 20 | 紫薇 / Lagerstroemia indica | 20_Lagerstroemia_indica_living.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Bunga_dari_pohon_Bungur_Lagerstroemia_indica.jpg)；CC BY-SA 4.0；Wadaihangit | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 15 | 21 | 豹猫 / Prionailurus bengalensis | 21_Prionailurus_bengalensis.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Prionailurus_bengalensis_bengalensis_2-D%C3%A9coupe.JPG)；CC BY-SA 3.0；Abujoy | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 16 | 24 | 灰喜鹊 / Cyanopica cyanus | 24_Cyanopica_cyanus.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Cyanopica_cyanus_Hong_Kong_4.jpg)；CC BY-SA 2.0；Charles Lam from Hong Kong, China | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 17 | 25 | 珠颈斑鸠 / Spilopelia chinensis | 25_Spilopelia_chinensis.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Spotted_dove_(Spilopelia_chinensis_suratensis).jpg)；CC BY-SA 4.0；Charles J. Sharp | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 18 | 26 | 白头鹎 / Pycnonotus sinensis | 26_Pycnonotus_sinensis.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Light-vented_bulbul_(Pycnonotus_sinensis_formosae)_Shuangyu.jpg)；CC BY-SA 4.0；Charles J. Sharp | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 19 | 30 | 环颈雉 / Phasianus colchicus | 30_Phasianus_colchicus_living.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Common_pheasant_(Phasianus_colchicus)_male_2.jpg)；CC BY-SA 4.0；Charles J. Sharp | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |
| 20 | 28 | 黑斑蛙 / Pelophylax nigromaculatus | 28_Pelophylax_nigromaculatus.jpg | image/jpeg | [来源](https://commons.wikimedia.org/wiki/File:Pelophylax_nigromaculatus_in_Hiroshima_03.jpg)；CC BY 4.0；ノボホショコロトソ | user01 | HTTP200；DB/磁盘SHA一致；deleted=0 |

原始素材及重传包：D:\北林\学习\javaweb\课设\本地开发记录\2026-12-03\真实媒体交付\M2真实图片素材与重传包.zip

完整CSV、原图URL、逐文件SHA和许可URL：D:\北林\学习\javaweb\课设\本地开发记录\2026-12-03\真实媒体交付\图片file_id清单.csv；元数据JSON与重传脚本均在同目录。

实际测试：Java8 mvn clean verify BUILD SUCCESS，314项、313通过、0失败、0错误、1跳过。新增6项回归覆盖本地400解析以及提交失败/回滚/成功/幂等关闭。真实HTTP15项全部通过（另有本表20次上传及内容读取）。

| HTTP用例 | 状态 | 结果 |
| --- | --- | --- |
| bad_query_type_400 | 400 | 通过 |
| bad_path_type_400 | 400 | 通过 |
| bad_page_type_400 | 400 | 通过 |
| missing_csrf_403 | 403 | 通过 |
| invalid_image_415 | 415 | 通过 |
| mime_mismatch_415 | 415 | 通过 |
| empty_file_422 | 422 | 通过 |
| valid_wav_upload_200 | 200 | 通过 |
| wav_read_200 | 200 | 通过 |
| image_20MiB_plus1_413 | 413 | 通过 |
| audio_10MiB_plus1_413 | 413 | 通过 |
| anonymous_upload_401 | 401 | 通过 |
| anonymous_content_401 | 401 | 通过 |
| other_user_content_denied | 404 | 通过 |
| other_user_private_list | 200 | 通过 |

合法音频为原创0.5秒440Hz PCM WAV，仅文件协议测试，file_id=21，不是物种声音样本，不表示成员3声音业务已完成。音频20份清单仍需双方协调，本轮未填造。

本轮只修成员2文件Controller、RelatedFileReadService、RelatedFileContent，新增2个测试；没有修改公共配置/接口或其他成员代码，未删除任何已有数据，未提交或推送。受控读取提交失败关闭采用真实Spring事务代理故障注入测试，未伪称真实DB断线故障验收；跨模块生产授权策略仍需owner接入，缺失保持503。
