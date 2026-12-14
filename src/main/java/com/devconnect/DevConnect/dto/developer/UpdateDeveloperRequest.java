package com.devconnect.DevConnect.dto.developer;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.List;

public class UpdateDeveloperRequest {

    private String name;
    private String phoneNumber;
    private String email;
    private String bio;
    private String city;
    private List<String> skills;
    private Double yearsOfExperience;
    private String githubUrl;
    private String linkedInUrl;

    @JsonIgnore
    private boolean nameProvided;
    @JsonIgnore
    private boolean phoneNumberProvided;
    @JsonIgnore
    private boolean emailProvided;
    @JsonIgnore
    private boolean bioProvided;
    @JsonIgnore
    private boolean cityProvided;
    @JsonIgnore
    private boolean skillsProvided;
    @JsonIgnore
    private boolean yearsOfExperienceProvided;
    @JsonIgnore
    private boolean githubUrlProvided;
    @JsonIgnore
    private boolean linkedInUrlProvided;

    public UpdateDeveloperRequest() {}

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.nameProvided = true;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        this.phoneNumberProvided = true;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailProvided = true;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
        this.bioProvided = true;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
        this.cityProvided = true;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
        this.skillsProvided = true;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
        this.yearsOfExperienceProvided = true;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
        this.githubUrlProvided = true;
    }

    public String getLinkedInUrl() {
        return linkedInUrl;
    }

    public void setLinkedInUrl(String linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
        this.linkedInUrlProvided = true;
    }

    @JsonIgnore
    public boolean hasName() {
        return nameProvided;
    }

    @JsonIgnore
    public boolean hasPhoneNumber() {
        return phoneNumberProvided;
    }

    @JsonIgnore
    public boolean hasEmail() {
        return emailProvided;
    }

    @JsonIgnore
    public boolean hasBio() {
        return bioProvided;
    }

    @JsonIgnore
    public boolean hasCity() {
        return cityProvided;
    }

    @JsonIgnore
    public boolean hasSkills() {
        return skillsProvided;
    }

    @JsonIgnore
    public boolean hasYearsOfExperience() {
        return yearsOfExperienceProvided;
    }

    @JsonIgnore
    public boolean hasGithubUrl() {
        return githubUrlProvided;
    }

    @JsonIgnore
    public boolean hasLinkedInUrl() {
        return linkedInUrlProvided;
    }
}
