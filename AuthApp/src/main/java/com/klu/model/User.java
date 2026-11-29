package com.klu.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String email;
    private String password;
    private boolean verified;
    private String otp;
	public void setName(Object name2) {
		// TODO Auto-generated method stub
		
	}
	public void setOtp(String otp2) {
		// TODO Auto-generated method stub
		
	}
	public void setEmail(Object email2) {
		// TODO Auto-generated method stub
		
	}
	public void setVerified(boolean b) {
		// TODO Auto-generated method stub
		
	}
	public Object getOtp() {
		// TODO Auto-generated method stub
		return null;
	}
	public boolean isVerified() {
		// TODO Auto-generated method stub
		return false;
	}
	public String getPassword() {
		// TODO Auto-generated method stub
		return null;
	}
	public String getEmail() {
		// TODO Auto-generated method stub
		return null;
	}
	public void setPassword(String encode) {
		// TODO Auto-generated method stub
		
	}
}