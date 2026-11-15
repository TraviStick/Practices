// Function to check if a group has at least one shared birthday
bool hasSharedBirthday(int n) {
// Store whether each day (1–365) has already been assigned
  vector<bool> birthday(366, false);
// Generate a random birthday for each person
  for (int i = 0; i < n; i++) {
    int bday = rand() % 365 + 1;
// If this birthday already exists, a match is found
    if (birthday[bday]) return true;
    birthday[bday] = true;
  }
// No shared birthdays were found
  return false;
}
// Number of people in each group and number of simulation trials
int groupSize = 23, trials = 10000;
// Repeat the birthday experiment many times
for (int i = 0; i < trials; i++)
// Count how many trials have at least one shared birthday
  if (hasSharedBirthday(groupSize))
    sharedCount++;