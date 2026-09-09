package com.mall.content.controller;
import com.mall.common.page.PageResult; import com.mall.common.result.Result; import com.mall.content.dto.ActivityDTO; import com.mall.content.service.ActivityService;
import jakarta.validation.constraints.Max; import jakarta.validation.constraints.Min; import java.time.LocalDate; import org.springframework.format.annotation.DateTimeFormat; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
@Validated @RestController @RequestMapping("/api/content/activities")
public class ActivityController { private final ActivityService service; public ActivityController(ActivityService service){this.service=service;}
 @GetMapping @PreAuthorize("hasAuthority('content:activity:view')") public Result<PageResult<ActivityDTO>> page(@RequestParam(defaultValue="1") @Min(1) long pageNum,@RequestParam(defaultValue="20") @Min(1) @Max(200) long pageSize,@RequestParam(required=false)String keyword,@RequestParam(required=false)Long activityType,@RequestParam(required=false)Long status,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate startDate,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate endDate){return Result.success(service.page(pageNum,pageSize,keyword,activityType,status,startDate,endDate));}
 @GetMapping("/{id}") @PreAuthorize("hasAuthority('content:activity:view')") public Result<ActivityDTO> get(@PathVariable Long id){return Result.success(service.get(id));}
}
