package com.hotel.config;

import com.hotel.model.Room;
import com.hotel.model.RoomStatus;
import com.hotel.model.RoomType;
import com.hotel.model.UserAccount;
import com.hotel.model.UserRole;
import com.hotel.repository.RoomRepository;
import com.hotel.repository.UserRepository;
import com.hotel.service.PasswordService;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedData(
        RoomRepository roomRepository,
        UserRepository userRepository,
        PasswordService passwordService
    ) {
        return args -> {
            if (!userRepository.existsByEmailIgnoreCase("admin@hotel.com")) {
                UserAccount admin = new UserAccount();
                admin.setFullName("System Admin");
                admin.setEmail("admin@hotel.com");
                admin.setPhone("9999999999");
                admin.setRole(UserRole.ADMIN);
                admin.setPasswordHash(passwordService.hashPassword("Admin@123"));
                userRepository.save(admin);
            }

            if (!userRepository.existsByEmailIgnoreCase("user@hotel.com")) {
                UserAccount user = new UserAccount();
                user.setFullName("Demo User");
                user.setEmail("user@hotel.com");
                user.setPhone("8888888888");
                user.setRole(UserRole.USER);
                user.setPasswordHash(passwordService.hashPassword("User@123"));
                userRepository.save(user);
            }

            if (roomRepository.count() > 0) {
                return;
            }

            Room r1 = new Room();
            r1.setRoomNumber("A101");
            r1.setType(RoomType.STANDARD);
            r1.setPricePerNight(new BigDecimal("2499.00"));
            r1.setCapacity(2);
            r1.setStatus(RoomStatus.AVAILABLE);
            r1.setDescription("Comfort room with city view and complimentary breakfast.");
            r1.setImageUrl("https://images.unsplash.com/photo-1566665797739-1674de7a421a?auto=format&fit=crop&w=1200&q=80");

            Room r2 = new Room();
            r2.setRoomNumber("B205");
            r2.setType(RoomType.DELUXE);
            r2.setPricePerNight(new BigDecimal("4299.00"));
            r2.setCapacity(3);
            r2.setStatus(RoomStatus.AVAILABLE);
            r2.setDescription("Deluxe room with balcony and workspace.");
            r2.setImageUrl("https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=1200&q=80");

            Room r3 = new Room();
            r3.setRoomNumber("C302");
            r3.setType(RoomType.SUITE);
            r3.setPricePerNight(new BigDecimal("6999.00"));
            r3.setCapacity(4);
            r3.setStatus(RoomStatus.MAINTENANCE);
            r3.setDescription("Suite under scheduled maintenance.");
            r3.setImageUrl("https://images.unsplash.com/photo-1578683010236-d716f9a3f461?auto=format&fit=crop&w=1200&q=80");

            Room r4 = new Room();
            r4.setRoomNumber("D410");
            r4.setType(RoomType.SUITE);
            r4.setPricePerNight(new BigDecimal("8999.00"));
            r4.setCapacity(5);
            r4.setStatus(RoomStatus.AVAILABLE);
            r4.setDescription("Luxury suite with premium lounge and sea view.");
            r4.setImageUrl("https://images.unsplash.com/photo-1631049307264-da0ec9d70304?auto=format&fit=crop&w=1200&q=80");

            roomRepository.saveAll(List.of(r1, r2, r3, r4));
        };
    }
}
