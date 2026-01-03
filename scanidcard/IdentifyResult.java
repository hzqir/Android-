package com.example.scanidcard;

public class IdentifyResult {

    public String Name;
    public String Sex;
    public String Nation;
    public String Birth;
    public String Address;
    public String IdNum;
    public String Authority;
    public String ValidDate;

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("===== 身份证识别结果 =====\n\n");
        sb.append("姓名：").append(Name).append("\n");
        sb.append("性别：").append(Sex).append("\n");
        sb.append("民族：").append(Nation).append("\n");
        sb.append("出生日期：").append(Birth).append("\n");
        sb.append("住址：").append(Address).append("\n");
        sb.append("身份证号：").append(IdNum).append("\n");

        if (Authority != null && !Authority.isEmpty()) {
            sb.append("签发机关：").append(Authority).append("\n");
        }
        if (ValidDate != null && !ValidDate.isEmpty()) {
            sb.append("有效期限：").append(ValidDate).append("\n");
        }
        return sb.toString();
    }
}
