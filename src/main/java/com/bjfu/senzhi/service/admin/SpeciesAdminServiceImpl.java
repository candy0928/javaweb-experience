package com.bjfu.senzhi.service.admin;

import com.bjfu.senzhi.entity.Species;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.SpeciesMapper;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 物种资料维护实现。方法名以 update 开头，AOP 会自动写入 operation_log。 */
@Service
public class SpeciesAdminServiceImpl implements SpeciesAdminService {

    @Autowired
    private SpeciesMapper speciesMapper;

    @Override
    @Transactional(readOnly = true)
    public SpeciessPage page(String keyword, String category, int pageNum, int pageSize) {
        int page = pageNum < 1 ? 1 : pageNum;
        long total = speciesMapper.countPage(keyword, category, null);
        java.util.List<Species> list =
                speciesMapper.selectPage(keyword, category, null, (page - 1) * pageSize, pageSize);
        return new SpeciessPage(list, total);
    }

    @Override
    @Transactional(readOnly = true)
    public Species detail(Long id) {
        if (id == null || id <= 0) {
            throw new BizException(422, "物种编号无效");
        }
        Species species = speciesMapper.selectForAdmin(id);
        if (species == null) {
            throw new BizException(404, "物种不存在或已删除");
        }
        return species;
    }

    @Override
    @Transactional
    public void updateInfo(Long id, String nameCn, String nameLatin, String protectionLevel,
                           String habitat, String morphology, String intro, String source, Long operatorId) {
        Species exists = detail(id);
        String cn = trim(nameCn);
        if (cn == null || cn.isEmpty()) {
            throw new BizException(422, "中文名不能为空");
        }
        if (cn.length() > 50) {
            throw new BizException(422, "中文名不超过 50 字");
        }
        String latin = trim(nameLatin);
        if (latin != null && latin.length() > 100) {
            throw new BizException(422, "学名不超过 100 字");
        }
        String level = trim(protectionLevel);
        if (level != null && !level.isEmpty() && !StatusDict.isValid(StatusDict.PROTECTION_LEVEL, level)) {
            throw new BizException(422, "保护级别取值无效");
        }
        String habitatText = limit(habitat, 300, "生境");
        String morphologyText = limit(morphology, 2000, "形态特征");
        String introText = limit(intro, 2000, "物种介绍");
        String sourceText = limit(source, 300, "资料来源");

        int updated = speciesMapper.updateAdminFields(exists.getId(), cn, latin,
                emptyToNull(level), habitatText, morphologyText, introText, sourceText, operatorId);
        if (updated != 1) {
            throw new BizException(409, "物种资料已变化，请刷新后重试");
        }
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    private String limit(String value, int max, String label) {
        String text = trim(value);
        if (text == null || text.isEmpty()) {
            return null;
        }
        if (text.length() > max) {
            throw new BizException(422, label + "不超过 " + max + " 字");
        }
        return text;
    }
}
