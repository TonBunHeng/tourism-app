package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class BusinessListData {

    @SerializedName("businesses")
    private List<BusinessBranchDto> businesses;

    public List<BusinessBranchDto> getBusinesses() {
        return businesses;
    }
}
