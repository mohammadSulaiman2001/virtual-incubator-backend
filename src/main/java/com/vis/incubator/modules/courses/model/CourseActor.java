package com.vis.incubator.modules.courses.model;

import com.vis.incubator.modules.staff.model.StaffUser;
import com.vis.incubator.modules.user.model.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Exactly one FK is populated: staff and ecosystem IDs belong to separate namespaces. */
@Embeddable
@Getter
@NoArgsConstructor
public class CourseActor {
    @ManyToOne(fetch = FetchType.LAZY)
    private User user;
    @ManyToOne(fetch = FetchType.LAZY)
    private StaffUser staffUser;

    public static CourseActor ecosystem(User user) {
        CourseActor actor = new CourseActor();
        actor.user = user;
        return actor;
    }

    public static CourseActor staff(StaffUser staff) {
        CourseActor actor = new CourseActor();
        actor.staffUser = staff;
        return actor;
    }

    public Long getId() { return staffUser != null ? staffUser.getId() : user.getId(); }
    public String getRealm() { return staffUser != null ? "STAFF" : "ECOSYSTEM"; }
}
