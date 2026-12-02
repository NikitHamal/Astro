/** Hash routing: #space/id. The gallery listens, screens only ever call go(). */
export const go = (space: string, id: string) => {
  window.location.hash = `${space}/${id}`;
};

export const parseHash = (): { space: string; id: string } => {
  const [space = "", id = ""] = window.location.hash.replace("#", "").split("/");
  return { space, id };
};
