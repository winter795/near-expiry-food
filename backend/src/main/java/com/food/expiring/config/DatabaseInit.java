package com.food.expiring.config;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.food.expiring.entity.Users;
import com.food.expiring.mapper.UsersMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DatabaseInit implements CommandLineRunner {

    private final UsersMapper usersMapper;
    private final PasswordEncoder passwordEncoder;

    public DatabaseInit(UsersMapper usersMapper, PasswordEncoder passwordEncoder) {
        this.usersMapper = usersMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        // 检查是否已有用户，如果没有则创建默认用户
        Long count = usersMapper.selectCount(new QueryWrapper<>());
        if (count == 0) {
            createDefaultUsers();
        } else {
            // 检查是否存在管理员账号，如果不存在则创建
            Long adminCount = usersMapper.selectCount(new QueryWrapper<Users>().eq("role", "admin"));
            if (adminCount == 0) {
                Users admin = new Users();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("admin123"));
                admin.setRole("admin");
                admin.setStatus(1);
                admin.setPhone("13800000000");
                admin.setEmail("admin@food.com");
                usersMapper.insert(admin);
                System.out.println("管理员账号创建完成!");
            }
        }
    }

    private void createDefaultUsers() {
        Users admin = new Users();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setRole("admin");
        admin.setStatus(1);
        admin.setPhone("13800000000");
        admin.setEmail("admin@food.com");
        usersMapper.insert(admin);

        Users customer = new Users();
        customer.setUsername("customer");
        customer.setNickname("测试用户小明");
        customer.setPassword(passwordEncoder.encode("123456"));
        customer.setRole("customer");
        customer.setStatus(1);
        customer.setPhone("13800000001");
        customer.setEmail("customer@food.com");
        usersMapper.insert(customer);

        Users merchant = new Users();
        merchant.setUsername("merchant");
        merchant.setPassword(passwordEncoder.encode("123456"));
        merchant.setRole("merchant");
        merchant.setStatus(1);
        merchant.setPhone("13800000002");
        merchant.setEmail("merchant@food.com");
        usersMapper.insert(merchant);

        Users cs = new Users();
        cs.setUsername("cs");
        cs.setPassword(passwordEncoder.encode("123456"));
        cs.setRole("cs");
        cs.setStatus(1);
        cs.setPhone("13800000003");
        cs.setEmail("cs@food.com");
        usersMapper.insert(cs);

        System.out.println("默认用户创建完成!");
    }
}
