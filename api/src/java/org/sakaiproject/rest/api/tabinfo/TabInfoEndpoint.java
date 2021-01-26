package org.sakaiproject.rest.api.tabinfo;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/tabinfo")
public class TabInfoEndpoint {

  @GetMapping("/{direction}/{count}")
  public ResponseEntity<Void> getChange(
      @PathVariable("direction") String direction, @PathVariable("count") int count) {
    log.info(
        "Tab count " + (direction.equals("increase") ? "increased" : "decreased") + " to " + count);
    return ResponseEntity.ok().build();
  }
}
