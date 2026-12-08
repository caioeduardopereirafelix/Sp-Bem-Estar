variable "project" {
  type    = string
  default = "spbemestar"
}

variable "region" {
  type    = string
  default = "us-east-1"
}

variable "instance_type" {
  type    = string
  default = "t3.small"
}

variable "volume_size_gb" {
  type    = number
  default = 30
}

variable "alert_email" {
  type = string
}

variable "domain" {
  type    = string
  default = ""
}

variable "privacy_controller" {
  type    = string
  default = ""
}

variable "github_repository" {
  type    = string
  default = "caioeduardopereirafelix/Sp-Bem-Estar"
}

variable "github_owner_id" {
  type    = string
  default = "208014248"
}

variable "github_repository_id" {
  type    = string
  default = "1421411213"
}

variable "github_branch" {
  type    = string
  default = "main"
}

variable "create_github_oidc_provider" {
  type    = bool
  default = true
}

variable "monthly_budget_usd" {
  type    = number
  default = 25
}
