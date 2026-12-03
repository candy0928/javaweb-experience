package com.bjfu.senzhi.service.impl.identify;

import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.identify.*;
import com.bjfu.senzhi.entity.identify.Individual;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.identify.IndividualMapper;
import com.bjfu.senzhi.service.FieldIntegration;
import com.bjfu.senzhi.service.identify.IndividualService;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

/** 不管理观察页面，不写observation；无随机编号、无物种表JOIN。 */
@Service
public class IndividualServiceImpl implements IndividualService {
    private final IndividualMapper db;
    @Autowired private com.bjfu.senzhi.mapper.identify.ObservationSelectionMapper selections;
    @Autowired(required=false) private com.bjfu.senzhi.service.identify.ObservationIndividualCreation observationCreation;
    // 旧分支尚未同步物种适配时拒绝依赖该能力的操作，不伪造有效物种。
    @Autowired(required=false) private FieldIntegration references;
    @Autowired public IndividualServiceImpl(IndividualMapper db) { this.db=db; }

    private Long actor() {
        Long user=CurrentUser.id();
        if(user==null || user<1) throw new BizException(401,"请先登录");
        return user;
    }
    private void id(Long value) {
        if(value==null || value<1) throw new BizException(422,"无效的编号");
    }
    private String text(String value,int max,boolean required) {
        String s=value==null?null:value.trim();
        if(s==null || s.isEmpty()) {
            if(required) throw new BizException(422,"个体编号不能为空，请手动填写");
            return null;
        }
        if(s.length()>max || s.chars().anyMatch(Character::isISOControl))
            throw new BizException(422,"个体信息长度超限或包含控制字符");
        return s;
    }
    private void species(Long species) {
        id(species);
        if(references==null) throw new BizException(503,"有效物种查询服务尚未就绪");
        if(!references.speciesExists(species)) throw new BizException(422,"物种不存在、未审核通过或已删除");
    }
    private void organization(Long org,Long user) {
        id(org);
        if(db.organizationExists(org)!=1) throw new BizException(422,"单位不存在、停用或已删除");
        if(db.member(org,user)<1) throw new BizException(403,"不在该单位的有效成员范围");
    }
    private void area(Long area,Long org) {
        if(area==null) return;
        id(area);
        if(db.areaExists(area,org)!=1) throw new BizException(422,"作业区不存在、不可用或不属于该单位");
    }
    private Individual accessible(Long individual,Long user,boolean lock) {
        id(individual);
        Individual row=lock?db.lockAccessible(individual,user):db.findAccessible(individual,user);
        if(row==null) throw new BizException(404,"个体不存在、已删除或无权访问");
        return row;
    }
    private IndividualView view(Individual r) {
        IndividualView v=new IndividualView();
        v.setId(r.getId());v.setSpeciesId(r.getSpeciesId());v.setOrgId(r.getOrgId());v.setAreaId(r.getAreaId());
        v.setIndividualCode(r.getIndividualCode());v.setIndividualName(r.getIndividualName());
        v.setFeatureDescription(r.getFeatureDescription());v.setRemark(r.getRemark());
        v.setCreateBy(r.getCreateBy());v.setCreateTime(r.getCreateTime());v.setUpdateTime(r.getUpdateTime());
        return v;
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public Long createIndividual(IndividualCreateCommand input) {
        Long user=actor();
        if(input==null) throw new BizException(422,"个体信息不能为空");
        organization(input.getOrgId(),user);species(input.getSpeciesId());area(input.getAreaId(),input.getOrgId());
        Individual r=new Individual();r.setOrgId(input.getOrgId());r.setSpeciesId(input.getSpeciesId());r.setAreaId(input.getAreaId());
        r.setIndividualCode(text(input.getIndividualCode(),50,true));r.setIndividualName(text(input.getIndividualName(),100,false));
        r.setFeatureDescription(text(input.getFeatureDescription(),1000,false));r.setRemark(text(input.getRemark(),500,false));
        r.setCreateBy(user);
        try {
            if(db.insert(r)!=1 || r.getId()==null) throw new BizException(409,"个体创建未完成");
        } catch(DuplicateKeyException ex) {
            // 唯一索引是并发防重的最终边界；已逻辑删除的编号也保留。
            throw new BizException(409,"该单位内个体编号已存在（含已删除档案），请核对原档案");
        }
        return r.getId();
    }
    @Override @Transactional(readOnly=true)
    public IndividualView getIndividual(Long individual) { return view(accessible(individual,actor(),false)); }

    @Override @Transactional(readOnly=true)
    public PageResult<IndividualView> listBySpecies(Long species,PageQuery page) {
        Long user=actor();species(species);
        PageQuery q=page==null?new PageQuery():new PageQuery(page.getPageNum(),page.getPageSize());
        long count=db.countBySpecies(species,user);
        long last=Math.max(1,(count+q.getPageSize()-1)/q.getPageSize());
        q.setPageNum((int)Math.min(q.getPageNum(),Math.min(last,Integer.MAX_VALUE/q.getPageSize())));
        List<IndividualView> result=new ArrayList<>();
        for(Individual r:db.listBySpecies(species,user,q.getOffset(),q.getPageSize())) result.add(view(r));
        return PageResult.of(count,q,result);
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public void updateIndividual(Long individual,IndividualUpdateCommand input) {
        Long user=actor();
        if(input==null) throw new BizException(422,"个体信息不能为空");
        Individual r=accessible(individual,user,true);
        // 以锁定档案的单位验证当前有效成员，不以创建人或前端orgId授权。
        organization(r.getOrgId(),user);species(r.getSpeciesId());area(input.getAreaId(),r.getOrgId());
        Individual changed=new Individual();changed.setId(r.getId());changed.setAreaId(input.getAreaId());
        changed.setIndividualName(text(input.getIndividualName(),100,false));
        changed.setFeatureDescription(text(input.getFeatureDescription(),1000,false));changed.setRemark(text(input.getRemark(),500,false));
        if(Objects.equals(r.getAreaId(),changed.getAreaId()) && Objects.equals(r.getIndividualName(),changed.getIndividualName())
            && Objects.equals(r.getFeatureDescription(),changed.getFeatureDescription()) && Objects.equals(r.getRemark(),changed.getRemark())) return;
        if(db.updateBasic(changed,user)!=1) throw new BizException(409,"个体权限或记录已变化，请刷新重试");
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public IndividualView validateForObservation(Long individual,Long species,Long org) {
        Long user=actor();id(species);id(org);
        Individual r=accessible(individual,user,true);
        if(!species.equals(r.getSpeciesId()) || !org.equals(r.getOrgId())) throw new BizException(422,"观察记录与个体的物种或单位不一致");
        organization(org,user);species(species);
        return view(r);
    }

    @Override @Transactional(rollbackFor=Exception.class)
    public IndividualView validateObservationSelection(Long individual,Long species,Long org){
        Long user=actor();id(individual);species(species);
        if(org!=null)organization(org,user);
        Individual row=selections.lock(individual);
        if(row==null)throw new BizException(404,"个体不存在或已删除");
        if(org==null ? !(user.equals(row.getCreateBy())||row.getOrgId()==null) : !org.equals(row.getOrgId()))
            throw new BizException(409,"不能关联其他单位的个体");
        if(!species.equals(row.getSpeciesId()))throw new BizException(422,"观察记录与个体物种不一致");
        return view(row);
    }
    @Override @Transactional(readOnly=true)
    public PageResult<IndividualView> listForObservation(Long species,Long org,PageQuery page){
        Long user=actor();species(species);if(org!=null)organization(org,user);
        PageQuery q=page==null?new PageQuery():new PageQuery(page.getPageNum(),page.getPageSize());
        long total=selections.count(species,org,user);
        q.setPageNum((int)Math.min(q.getPageNum(),Math.max(1,(total+q.getPageSize()-1)/q.getPageSize())));
        List<IndividualView> result=new ArrayList<>();for(Individual row:selections.page(species,org,user,q.getOffset(),q.getPageSize()))result.add(view(row));
        return PageResult.of(total,q,result);
    }

    @Override @Transactional(rollbackFor=Exception.class)
    public Long createForObservation(String contextKey,ObservationIndividualInput input){
        actor();
        if(observationCreation==null)throw new BizException(503,"现场个体创建适配尚未就绪");
        return observationCreation.create(contextKey,input);
    }
}
