package com.bjfu.senzhi.controller.identify;
import com.bjfu.senzhi.service.identify.*;import com.bjfu.senzhi.dto.*;import com.bjfu.senzhi.dto.identify.*;import com.bjfu.senzhi.service.RoleService;import com.bjfu.senzhi.util.CurrentUser;import com.bjfu.senzhi.exception.BizException;import org.springframework.stereotype.Controller;import org.springframework.beans.factory.annotation.Autowired;import org.springframework.web.bind.annotation.*;import java.util.*;
@Controller public class IdentifyReferenceController {
 @Autowired private IndividualService individuals;@Autowired private RoleService roles;
 @GetMapping("/api/identify/individual/options") @ResponseBody public Result<PageResult<IndividualView>> options(@RequestParam("speciesId")Long species,@RequestParam(value="pageNum",defaultValue="1")int page){Long user=CurrentUser.id();if(user==null)throw new BizException(401,"请先登录");if(!roles.hasFunc(user,"IDENTIFY"))throw new BizException(403,"无识别权限");return Result.ok(individuals.listBySpecies(species,new PageQuery(page,100)));}
}
